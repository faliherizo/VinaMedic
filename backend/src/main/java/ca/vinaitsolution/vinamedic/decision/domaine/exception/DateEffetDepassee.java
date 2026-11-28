package ca.vinaitsolution.vinamedic.decision.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/**
 * La date d'effet du brouillon est passée : l'approuver le rendrait rétroactif (ADR 0041, ADR 0048) ; un nouveau brouillon daté
 * d'aujourd'hui au plus tôt est rédigé (422).
 */
public class DateEffetDepassee extends RegleMetierViolee {

    public static final String CODE = "decision.regle.date-effet-depassee";

    public DateEffetDepassee() {
        super(CODE);
    }
}
