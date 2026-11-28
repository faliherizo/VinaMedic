package ca.vinaitsolution.vinamedic.consommation.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le tenant a atteint le nombre maximal de conversions d'unités (référentiel borné, lu en entier par chaque calcul). */
public class ConversionsTropNombreuses extends RegleMetierViolee {

    public static final String CODE = "consommation.conversion.limite-atteinte";

    public ConversionsTropNombreuses() {
        super(CODE);
    }
}
