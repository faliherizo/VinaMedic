package ca.vinaitsolution.vinamedic.incident.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Un événement clos par son rapport post-événement ne se modifie plus. */
public class EvenementClos extends RegleMetierViolee {

    public static final String CODE = "incident.evenement-clos";

    public EvenementClos() {
        super(CODE);
    }
}
