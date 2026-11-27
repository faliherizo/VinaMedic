package ca.vinaitsolution.vinamedic.laboratoire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Après un résultat final ou corrigé, seule une correction est acceptée. */
public class CorrectionAttendue extends RegleMetierViolee {

    public static final String CODE = "laboratoire.resultat.correction-attendue";

    public CorrectionAttendue() {
        super(CODE);
    }
}
