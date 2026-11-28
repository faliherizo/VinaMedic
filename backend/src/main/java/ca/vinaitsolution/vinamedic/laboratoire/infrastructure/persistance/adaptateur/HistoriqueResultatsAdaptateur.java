package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.HistoriqueResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatHistoriqueVue;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.depot.ResultatDepot;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa.ResultatJpa;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa.VersionResultatJpa;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.Optional;

/** Implémente le port publié de l'historique des résultats (Spring Data JPA, ADR 0009). */
@Repository
public class HistoriqueResultatsAdaptateur implements HistoriqueResultats {

    private final ResultatDepot depot;
    private final PorteeLocataire portee;

    public HistoriqueResultatsAdaptateur(ResultatDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultatHistoriqueVue> prelevesEntre(LocataireId locataire, LocalDateTime debut, LocalDateTime fin, int limite) {
        portee.appliquer(locataire);
        return depot.prelevesEntre(locataire.valeur(), debut, fin, PageRequest.of(0, limite)).stream()
                .map(HistoriqueResultatsAdaptateur::courante)
                .filter(vue -> !vue.preleveLe().isBefore(debut) && vue.preleveLe().isBefore(fin)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, List<UUID>> organismes(LocataireId locataire, Set<UUID> resultats) {
        if (resultats.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndIdIn(locataire.valeur(), resultats).stream()
                .collect(Collectors.toMap(ResultatJpa::id, resultat -> List.of(resultat.versions().getLast().organismes())));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResultatHistoriqueVue> parOrigine(LocataireId locataire, String systemeSource, String identifiantSource) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndSystemeSourceAndIdentifiantSource(locataire.valeur(), systemeSource, identifiantSource)
                .map(HistoriqueResultatsAdaptateur::courante);
    }

    private static ResultatHistoriqueVue courante(ResultatJpa resultat) {
        VersionResultatJpa version = resultat.versions().getLast();
        return new ResultatHistoriqueVue(resultat.id(), resultat.patientId(), Optional.ofNullable(version.sejourId()),
                version.typeSpecimenId(), List.of(version.organismes()), version.preleveLe());
    }
}
