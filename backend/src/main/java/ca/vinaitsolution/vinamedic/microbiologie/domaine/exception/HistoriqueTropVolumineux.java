package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La période ou le périmètre demandés au port publié comptent plus d'antibiogrammes que la limite : réduire la demande. */
public class HistoriqueTropVolumineux extends RegleMetierViolee {

    public static final String CODE = "microbiologie.historique.limite-depassee";

    public HistoriqueTropVolumineux() {
        super(CODE);
    }
}
