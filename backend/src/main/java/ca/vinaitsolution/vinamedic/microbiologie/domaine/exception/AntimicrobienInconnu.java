package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** La valeur du catalogue des antibiotiques ne désigne aucun antimicrobien du référentiel (VM-01) du tenant. */
public class AntimicrobienInconnu extends RegleMetierViolee {

    public static final String CODE = "microbiologie.antimicrobien.inconnu";

    public AntimicrobienInconnu() {
        super(CODE);
    }
}
