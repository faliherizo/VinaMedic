package ca.vinaitsolution.vinamedic.parcours.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le dernier mouvement effectif du séjour n'est pas celui que l'événement d'annulation vise (A12 : transfert, A13 : sortie). */
public class AnnulationImpossible extends RegleMetierViolee {

    public static final String CODE = "parcours.annulation-impossible";

    public AnnulationImpossible() {
        super(CODE);
    }
}
