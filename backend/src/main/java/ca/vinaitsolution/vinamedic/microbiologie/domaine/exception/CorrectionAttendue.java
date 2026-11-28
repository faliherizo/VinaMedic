package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** L'antibiogramme est définitif : seule une correction (statut C) peut lui succéder, jamais un préliminaire. */
public class CorrectionAttendue extends RegleMetierViolee {

    public static final String CODE = "microbiologie.antibiogramme.correction-attendue";

    public CorrectionAttendue() {
        super(CODE);
    }
}
