package ca.vinaitsolution.vinamedic.microbiologie.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Le périmètre demandé (unités × période) compte trop de présences pour un calcul : réduire la période ou les unités (422). */
public class PerimetreCumulTropLarge extends RegleMetierViolee {

    public static final String CODE = "microbiologie.cumul.perimetre-trop-large";

    public PerimetreCumulTropLarge() {
        super(CODE);
    }
}
