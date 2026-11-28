package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** L'interprétation transmise (OBX-8) n'est ni S, ni I, ni R : le message est mis en exception, rien n'est deviné. */
public class InterpretationIllisible extends RegleMetierViolee {

    public static final String CODE = "microbiologie.sensibilite.interpretation-illisible";

    public InterpretationIllisible() {
        super(CODE);
    }
}
