package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Période d'analyse d'un antibiogramme cumulé (R-9 de VM-14) : du premier au dernier jour, bornes incluses, au plus
 * {@value #JOURS_MAXIMUM} jours (cinq ans) — la borne protège la base autant que la lisibilité.
 */
public record PeriodeAnalyse(LocalDate du, LocalDate au) {

    public static final String INVALIDE = "microbiologie.cumul.periode-invalide";
    public static final String TROP_LONGUE = "microbiologie.cumul.periode-trop-longue";
    public static final long JOURS_MAXIMUM = 1_827;

    public PeriodeAnalyse {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        if (au.isBefore(du)) {
            throw ValidationEchouee.surLeChamp("au", INVALIDE);
        }
        if (ChronoUnit.DAYS.between(du, au) + 1 > JOURS_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("au", TROP_LONGUE);
        }
    }

    /** Premier instant de la période. */
    public LocalDateTime debut() {
        return du.atStartOfDay();
    }

    /** Premier instant qui suit la période (borne exclue). */
    public LocalDateTime fin() {
        return au.plusDays(1).atStartOfDay();
    }
}
