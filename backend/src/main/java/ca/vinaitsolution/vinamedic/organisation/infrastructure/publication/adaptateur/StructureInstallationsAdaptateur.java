package ca.vinaitsolution.vinamedic.organisation.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.organisation.application.port.StructureInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationStructureVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.organisation.infrastructure.persistance.sql.StructureInstallationsSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Implémente le port publié en deux requêtes (installations, unités du tenant), unités rattachées en mémoire (aucun N+1). */
@Component
public class StructureInstallationsAdaptateur implements StructureInstallations {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public StructureInstallationsAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<InstallationStructureVue> installations(LocataireId locataire) {
        portee.appliquer(locataire);
        Map<UUID, List<UniteVue>> unites = jdbc.sql(StructureInstallationsSql.UNITES).param("locataire", locataire.valeur())
                .query((ligne, rang) -> new UniteVue(ligne.getObject("id", UUID.class), ligne.getObject("installation_id", UUID.class),
                        ligne.getString("code"), ligne.getString("nom"))).list().stream()
                .collect(Collectors.groupingBy(UniteVue::installationId));
        return jdbc.sql(StructureInstallationsSql.INSTALLATIONS).param("locataire", locataire.valeur())
                .param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> {
                    UUID id = ligne.getObject("id", UUID.class);
                    return new InstallationStructureVue(id, ligne.getString("code"), ligne.getString("nom"),
                            unites.getOrDefault(id, List.of()));
                }).list();
    }
}
