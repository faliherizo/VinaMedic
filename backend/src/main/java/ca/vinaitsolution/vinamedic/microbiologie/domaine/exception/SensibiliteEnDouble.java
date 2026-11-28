package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le même antimicrobien, par la même méthode, figure deux fois dans un isolat : laquelle croire ? Le message est mis en exception. */
public class SensibiliteEnDouble extends RegleMetierViolee {

    public static final String CODE = "microbiologie.sensibilite.en-double";

    public SensibiliteEnDouble() {
        super(CODE);
    }
}
