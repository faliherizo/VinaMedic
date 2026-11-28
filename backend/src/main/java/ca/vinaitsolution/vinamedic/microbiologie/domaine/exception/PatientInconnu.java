package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Usager inconnu du tenant, dont celui d'un autre tenant : 404, sans rien révéler. */
public class PatientInconnu extends RessourceIntrouvable {

    public static final String CODE = "microbiologie.patient-introuvable";

    public PatientInconnu() {
        super(CODE);
    }
}
