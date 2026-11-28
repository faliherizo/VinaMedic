package ca.vinaitsolution.vinamedic.consommation.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Usager inconnu du tenant, dont celui d'un autre tenant : 404, sans rien révéler. */
public class PatientIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "consommation.patient.introuvable";

    public PatientIntrouvable() {
        super(CODE);
    }
}
