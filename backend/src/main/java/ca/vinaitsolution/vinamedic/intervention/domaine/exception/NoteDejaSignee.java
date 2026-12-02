package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ConflitMetier;

/** La version courante de la note est déjà signée : 409. */
public class NoteDejaSignee extends ConflitMetier {

    public static final String CODE = "intervention.note.deja-signee";

    public NoteDejaSignee() {
        super(CODE);
    }
}
