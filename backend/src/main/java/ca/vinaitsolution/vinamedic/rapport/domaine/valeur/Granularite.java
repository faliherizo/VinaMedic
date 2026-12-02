package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;

/** Découpage d'une période de corrélation (ADR 0056) : mois ou trimestre civil. */
public enum Granularite {
    MOIS,
    TRIMESTRE;

    /** Dernier jour de la tranche (mois ou trimestre civil) qui contient ce jour. */
    public LocalDate finDeTranche(LocalDate jour) {
        if (this == MOIS) {
            return jour.with(TemporalAdjusters.lastDayOfMonth());
        }
        LocalDate dernierMois = jour.withMonth((jour.get(IsoFields.QUARTER_OF_YEAR) * 3));
        return dernierMois.with(TemporalAdjusters.lastDayOfMonth());
    }

    /** Libellé neutre de la tranche commençant ce jour : « 2026-04 » ou « 2026-T2 ». */
    public String libelle(LocalDate debut) {
        if (this == MOIS) {
            return debut.toString().substring(0, 7);
        }
        return debut.getYear() + "-T" + debut.get(IsoFields.QUARTER_OF_YEAR);
    }
}
