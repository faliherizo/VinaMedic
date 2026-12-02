package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** Le modèle de note n'existe pas dans le tenant : 404. */
public class ModeleNoteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "intervention.modele.introuvable";

    public ModeleNoteIntrouvable() {
        super(CODE);
    }
}
