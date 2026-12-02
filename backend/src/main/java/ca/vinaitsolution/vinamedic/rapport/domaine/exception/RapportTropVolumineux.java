package ca.vinaitsolution.vinamedic.rapport.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le rapport compterait plus de 2 000 lignes : 422, jamais tronqué ; resserrer les filtres. */
public class RapportTropVolumineux extends RegleMetierViolee {

    public static final String CODE = "rapport.volume-depasse";

    public RapportTropVolumineux() {
        super(CODE);
    }
}
