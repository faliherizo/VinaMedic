package ca.vinaitsolution.vinamedic.intervention.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le catalogue des types de document n'est pas désigné : 422. */
public class TypesDocumentsNonDesignes extends RegleMetierViolee {

    public static final String CODE = "intervention.note.types-documents-non-designes";

    public TypesDocumentsNonDesignes() {
        super(CODE);
    }
}
