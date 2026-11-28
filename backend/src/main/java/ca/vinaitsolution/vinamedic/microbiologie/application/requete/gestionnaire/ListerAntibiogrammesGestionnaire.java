package ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.mappeur.LibellesAntibiogrammeMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.ListerAntibiogrammesRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeDetailVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;

/**
 * Antibiogrammes d'un usager, paginés, avec les libellés en vigueur ; un usager inconnu du tenant, dont celui d'un autre tenant,
 * est introuvable (404).
 */
public class ListerAntibiogrammesGestionnaire {

    private final AntibiogrammeLecture lecture;
    private final RepertoirePatients patients;
    private final LibellesAntibiogrammeMappeur libelles;

    public ListerAntibiogrammesGestionnaire(AntibiogrammeLecture lecture, RepertoirePatients patients,
                                            LibellesAntibiogrammeMappeur libelles) {
        this.lecture = lecture;
        this.patients = patients;
        this.libelles = libelles;
    }

    public Page<AntibiogrammeDetailVue> traiter(ListerAntibiogrammesRequete requete) {
        LocataireId locataire = requete.locataire();
        if (!patients.existe(locataire, requete.patient().toString())) {
            throw new PatientInconnu();
        }
        return libelles.detailler(locataire, lecture.duPatient(locataire, new PatientRef(requete.patient()), requete.pagination()));
    }
}
