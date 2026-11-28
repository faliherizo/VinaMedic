package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La fenêtre compte plus d'administrations que la ligne du temps n'en compose : réduire la fenêtre (jamais tronquer). */
public class LigneTempsTropVolumineuse extends RegleMetierViolee {

    public static final String CODE = "suivi.ligne-temps.trop-volumineuse";

    public LigneTempsTropVolumineuse() {
        super(CODE);
    }
}
