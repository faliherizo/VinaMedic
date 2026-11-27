package ca.vinaitsolution.vinamedic.organisation.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** L'opération exige une installation ouverte. */
public class InstallationFermee extends RegleMetierViolee {

    public static final String CODE = "organisation.installation.fermee";

    public InstallationFermee() {
        super(CODE);
    }
}
