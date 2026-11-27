package ca.vinaitsolution.vinamedic.organisation.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La date de fermeture précède le début d'activité. */
public class FermetureInvalide extends RegleMetierViolee {

    public static final String CODE = "organisation.installation.fermeture-invalide";

    public FermetureInvalide() {
        super(CODE);
    }
}
