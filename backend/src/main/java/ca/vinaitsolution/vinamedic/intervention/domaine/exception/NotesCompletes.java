package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** L'intervention compte déjà son nombre maximal de notes (20) : 422. */
public class NotesCompletes extends RegleMetierViolee {

    public static final String CODE = "intervention.note.limite-atteinte";

    public NotesCompletes() {
        super(CODE);
    }
}
