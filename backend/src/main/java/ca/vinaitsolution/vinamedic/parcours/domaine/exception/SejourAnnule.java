package ca.vinaitsolution.vinamedic.parcours.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** VM-20 : l'admission du séjour a été annulée (A11) ; il ne reçoit plus ni mouvement, ni sortie, ni annulation. */
public class SejourAnnule extends RegleMetierViolee {

    public static final String CODE = "parcours.sejour.annule";

    public SejourAnnule() {
        super(CODE);
    }
}
