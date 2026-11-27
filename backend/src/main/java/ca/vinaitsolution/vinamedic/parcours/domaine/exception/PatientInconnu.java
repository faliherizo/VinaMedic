package ca.vinaitsolution.vinamedic.parcours.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Le patient visé n'existe pas dans le tenant : 404, comme pour toute ressource d'un autre tenant (ADR 0004). */
public class PatientInconnu extends RessourceIntrouvable {

    public static final String CODE = "parcours.patient-introuvable";

    public PatientInconnu() {
        super(CODE);
    }
}
