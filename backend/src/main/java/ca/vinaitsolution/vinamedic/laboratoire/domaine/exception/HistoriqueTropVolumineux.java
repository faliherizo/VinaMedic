package ca.vinaitsolution.vinamedic.laboratoire.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La période demandée au port publié compte plus de résultats ou de mesures que la limite : réduire la demande. */
public class HistoriqueTropVolumineux extends RegleMetierViolee {

    public static final String CODE = "laboratoire.historique.limite-depassee";

    public HistoriqueTropVolumineux() {
        super(CODE);
    }
}
