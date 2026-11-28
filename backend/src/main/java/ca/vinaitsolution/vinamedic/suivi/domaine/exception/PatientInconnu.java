package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Usager inconnu du tenant, dont celui d'un autre tenant : 404, sans rien révéler ni rien consigner. */
public class PatientInconnu extends RessourceIntrouvable {

    public static final String CODE = "suivi.patient-introuvable";

    public PatientInconnu() {
        super(CODE);
    }
}
