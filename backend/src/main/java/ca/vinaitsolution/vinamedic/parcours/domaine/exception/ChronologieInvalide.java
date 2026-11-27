package ca.vinaitsolution.vinamedic.parcours.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Un mouvement ou une sortie ne précède jamais le dernier mouvement du séjour. */
public class ChronologieInvalide extends RegleMetierViolee {

    public static final String CODE = "parcours.mouvement.chronologie-invalide";

    public ChronologieInvalide() {
        super(CODE);
    }
}
