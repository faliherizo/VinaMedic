package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.LaboratoireLecture;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.depot.ResultatDepot;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.mappeur.LaboratoirePersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;


@Repository
public class LaboratoireLectureAdaptateur implements LaboratoireLecture {

    private final ResultatDepot depot;
    private final PorteeLocataire portee;

    public LaboratoireLectureAdaptateur(ResultatDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ResultatVue> resultats(LocataireId locataire, PatientRef patient, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<ResultatVue> page = depot.findByLocataireIdAndPatientIdOrderByRecuLeDescIdAsc(
                locataire.valeur(), patient.valeur(), PageRequest.of(pagination.page() - 1, pagination.taille()))
                .map(LaboratoirePersistanceMappeur::resultatVue);
        return new Page<>(page.getContent(), pagination.page(), pagination.taille(), page.getTotalElements());
    }
}
