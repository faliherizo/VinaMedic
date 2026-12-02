package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La note compte déjà son nombre maximal de versions (50) : 422. */
public class NoteComplete extends RegleMetierViolee {

    public static final String CODE = "intervention.note.versions-completes";

    public NoteComplete() {
        super(CODE);
    }
}
