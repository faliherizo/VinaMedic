package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.identite.application.port.AnnuaireLecture;
import ca.vinaitsolution.vinamedic.identite.application.vue.CorrespondanceGroupeVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.application.vue.PlageReseauVue;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.CorrespondanceGroupeDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.JournalAccesDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.PlageReseauInterneDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.mappeur.AnnuairePersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Lectures paginées de l'administration de l'annuaire, des plages internes et du journal des accès, dans la portée du tenant. */
@Component
public class AnnuaireLectureAdaptateur implements AnnuaireLecture {

    private final CorrespondanceGroupeDepot correspondances;
    private final PlageReseauInterneDepot plages;
    private final JournalAccesDepot journal;
    private final PorteeLocataire portee;

    public AnnuaireLectureAdaptateur(CorrespondanceGroupeDepot correspondances, PlageReseauInterneDepot plages, JournalAccesDepot journal,
                                     PorteeLocataire portee) {
        this.correspondances = correspondances;
        this.plages = plages;
        this.journal = journal;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CorrespondanceGroupeVue> correspondances(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        return page(correspondances.findByLocataireIdOrderByGroupeAscIdAsc(locataire.valeur(), demande(pagination))
                .map(AnnuairePersistanceMappeur::vue), pagination);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PlageReseauVue> plages(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        return page(plages.findByLocataireIdOrderByPlageAscIdAsc(locataire.valeur(), demande(pagination))
                .map(AnnuairePersistanceMappeur::vue), pagination);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EntreeJournalAccesVue> journal(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        return page(journal.findByLocataireIdOrderByHorodatageDescIdAsc(locataire.valeur(), demande(pagination))
                .map(AnnuairePersistanceMappeur::vue), pagination);
    }

    private static PageRequest demande(Pagination pagination) {
        return PageRequest.of(pagination.page() - 1, pagination.taille());
    }

    private static <T> Page<T> page(org.springframework.data.domain.Page<T> lue, Pagination pagination) {
        return new Page<>(lue.getContent(), pagination.page(), pagination.taille(), lue.getTotalElements());
    }
}
