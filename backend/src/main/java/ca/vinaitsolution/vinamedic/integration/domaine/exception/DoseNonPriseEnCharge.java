package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RegleMetierViolee;

/** Statut d'achèvement (RXA-20, table HL7 0322) ou action (RXA-21, table HL7 0206) hors des valeurs prises en charge. */
public final class DoseNonPriseEnCharge extends RegleMetierViolee {

    public static final String STATUT = "integration.pharmacie.statut-non-pris-en-charge";
    public static final String ACTION = "integration.pharmacie.action-non-prise-en-charge";

    private DoseNonPriseEnCharge(String code) {
        super(code);
    }

    public static DoseNonPriseEnCharge statut() {
        return new DoseNonPriseEnCharge(STATUT);
    }

    public static DoseNonPriseEnCharge action() {
        return new DoseNonPriseEnCharge(ACTION);
    }
}
