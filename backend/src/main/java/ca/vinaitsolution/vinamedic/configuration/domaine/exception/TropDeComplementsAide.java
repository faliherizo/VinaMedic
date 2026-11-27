package ca.vinaitsolution.vinamedic.configuration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le tenant a déjà un complément d'aide pour le nombre maximal d'écrans (MT-11, ressources bornées) : un nouvel écran est refusé. */
public class TropDeComplementsAide extends RegleMetierViolee {

    public static final String CODE = "configuration.aide.trop-de-complements";

    public TropDeComplementsAide() {
        super(CODE);
    }
}
