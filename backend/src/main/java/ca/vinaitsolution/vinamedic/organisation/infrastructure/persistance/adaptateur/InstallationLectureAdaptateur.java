package ca.vinaitsolution.vinamedic.organisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.organisation.application.port.InstallationLecture;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.UniteId;
import ca.vinaitsolution.vinamedic.organisation.infrastructure.persistance.mappeur.OrganisationLigneMappeur;
import ca.vinaitsolution.vinamedic.organisation.infrastructure.persistance.sql.OrganisationSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public class InstallationLectureAdaptateur implements InstallationLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public InstallationLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<InstallationVue> lister(LocataireId locataire, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.LISTE).param("locataire", locataire.valeur()).param("jour", aujourdhui)
                .param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> OrganisationLigneMappeur.vue(ligne)).list();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InstallationVue> parIdentifiant(LocataireId locataire, InstallationId id, LocalDate aujourdhui) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.VUE_PAR_IDENTIFIANT).param("locataire", locataire.valeur())
                .param("jour", aujourdhui).param("id", id.valeur())
                .query((ligne, rang) -> OrganisationLigneMappeur.vue(ligne)).optional();
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<UniteVue> unites(LocataireId locataire, InstallationId installation) {
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.UNITES).param("locataire", locataire.valeur())
                .param("installation", installation.valeur()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> OrganisationLigneMappeur.unite(ligne)).list();
    }

    /** Aucun identifiant : aucune lecture (« IN () » n'est pas du SQL valide). */
    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<InstallationVue> parIdentifiants(LocataireId locataire, Set<InstallationId> ids, LocalDate aujourdhui) {
        if (ids.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.VUES_PAR_IDENTIFIANTS).param("locataire", locataire.valeur()).param("jour", aujourdhui)
                .param("ids", ids.stream().map(InstallationId::valeur).toList()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> OrganisationLigneMappeur.vue(ligne)).list();
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<UniteVue> unitesParIdentifiants(LocataireId locataire, Set<UniteId> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return jdbc.sql(OrganisationSql.UNITES_PAR_IDENTIFIANTS).param("locataire", locataire.valeur())
                .param("ids", ids.stream().map(UniteId::valeur).toList()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> OrganisationLigneMappeur.unite(ligne)).list();
    }
}
