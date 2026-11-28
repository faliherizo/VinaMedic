package ca.vinaitsolution.vinamedic.pharmacie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Usager inconnu du tenant, dont celui d'un autre tenant : 404 indistinct, sans rien révéler (écart E-10). */
public class UsagerIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "pharmacie.patient.introuvable";

    public UsagerIntrouvable() {
        super(CODE);
    }
}
