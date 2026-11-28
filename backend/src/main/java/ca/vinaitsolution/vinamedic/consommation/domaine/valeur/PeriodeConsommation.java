package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Période d'un calcul de consommation, jours inclus, au plus {@value #JOURS_MAXIMUM} jours (ADR 0047 : un calcul à la lecture
 * reste borné ; un rapport pluriannuel compose des périodes d'un an au plus).
 */
public record PeriodeConsommation(LocalDate du, LocalDate au) {

    public static final int JOURS_MAXIMUM = 366;
    static final String REQUISE = "consommation.periode.requise";
    static final String INVERSEE = "consommation.periode.inversee";
    static final String TROP_LONGUE = "consommation.periode.trop-longue";

    public PeriodeConsommation {
        if (du == null) {
            throw ValidationEchouee.surLeChamp("du", REQUISE);
        }
        if (au == null) {
            throw ValidationEchouee.surLeChamp("au", REQUISE);
        }
        if (au.isBefore(du)) {
            throw ValidationEchouee.surLeChamp("au", INVERSEE);
        }
        if (ChronoUnit.DAYS.between(du, au) + 1 > JOURS_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("au", TROP_LONGUE);
        }
    }

    public boolean contient(LocalDate jour) {
        return !jour.isBefore(du) && !jour.isAfter(au);
    }
}
