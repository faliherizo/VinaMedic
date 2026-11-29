package ca.vinaitsolution.vinamedic.suivi.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La portée de la liste compte plus de membres que la borne de composition : 422, jamais une liste tronquée (ADR 0053). */
public class ListeTropVolumineuse extends RegleMetierViolee {

    public static final String CODE = "suivi.liste-travail.trop-volumineuse";

    public ListeTropVolumineuse() {
        super(CODE);
    }
}
