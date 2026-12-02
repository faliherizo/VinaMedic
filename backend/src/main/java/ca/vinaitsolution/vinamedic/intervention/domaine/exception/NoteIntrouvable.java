package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RessourceIntrouvable;

/** La note n'existe pas dans le tenant : 404. */
public class NoteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "intervention.note.introuvable";

    public NoteIntrouvable() {
        super(CODE);
    }
}
