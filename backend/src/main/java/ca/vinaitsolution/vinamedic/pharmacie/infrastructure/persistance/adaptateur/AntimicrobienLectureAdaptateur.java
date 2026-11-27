package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.mappeur.AntimicrobienVueMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.AntimicrobienDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmaciePersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** Page triée par code ; l'état à la date de référence est calculé par l'agrégat (une seule règle, celle du domaine). */
@Repository
public class AntimicrobienLectureAdaptateur implements AntimicrobienLecture {

    private final AntimicrobienDepot depot;
    private final PorteeLocataire portee;

    public AntimicrobienLectureAdaptateur(AntimicrobienDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AntimicrobienVue> lister(LocataireId locataire, LocalDate reference, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<AntimicrobienVue> page = depot.findByLocataireIdOrderByCodeAsc(locataire.valeur(),
                        PageRequest.of(pagination.page() - 1, pagination.taille()))
                .map(ligne -> AntimicrobienVueMappeur.vue(PharmaciePersistanceMappeur.antimicrobien(ligne), reference));
        return new Page<>(page.getContent(), pagination.page(), pagination.taille(), page.getTotalElements());
    }
}
