package ca.vinaitsolution.vinamedic.rapport.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Le modèle de rapport n'existe pas dans le tenant : 404. */
public class ModeleRapportIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "rapport.modele.introuvable";

    public ModeleRapportIntrouvable() {
        super(CODE);
    }
}
