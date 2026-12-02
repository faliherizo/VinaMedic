package ca.vinaitsolution.vinamedic.parcours.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.AdmissionsPatient;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.depot.SejourDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/** Admission en cours d'un usager (VM-13), par la même lecture que {@code RepertoireSejours#enCoursLe}. */
@Component
public class AdmissionsPatientAdaptateur implements AdmissionsPatient {

    private final SejourDepot depot;
    private final PorteeLocataire portee;

    public AdmissionsPatientAdaptateur(SejourDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AdmissionEnCoursVue> enCoursLe(LocataireId locataire, String patient, LocalDateTime moment) {
        portee.appliquer(locataire);
        return depot.enCoursLe(locataire.valeur(), UUID.fromString(patient), moment)
                .map(sejour -> new AdmissionEnCoursVue(sejour.numeroVisite(), sejour.installationId()));
    }
}
