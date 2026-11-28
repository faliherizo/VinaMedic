package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Fenêtre de jours civils de la ligne du temps (VM-08) : du premier au dernier jour inclus, au plus {@value #JOURS_MAXIMUM} jours.
 * L'axe commun aux familles est la suite de ses jours.
 */
public record FenetreJours(LocalDate du, LocalDate au) {

    public static final int JOURS_MAXIMUM = 92;
    public static final int JOURS_PAR_DEFAUT = 14;
    public static final String INVALIDE = "suivi.ligne-temps.periode-invalide";

    public FenetreJours {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        if (au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= JOURS_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("au", INVALIDE);
        }
    }

    /**
     * Fenêtre demandée : bornes fournies, ou {@value #JOURS_PAR_DEFAUT} jours déduits de la borne fournie, ou les
     * {@value #JOURS_PAR_DEFAUT} jours finissant aujourd'hui.
     */
    public static FenetreJours demandee(Optional<LocalDate> du, Optional<LocalDate> au, LocalDate aujourdhui) {
        LocalDate fin = au.orElseGet(() -> du.map(debut -> debut.plusDays(JOURS_PAR_DEFAUT - 1L)).orElse(aujourdhui));
        return new FenetreJours(du.orElseGet(() -> fin.minusDays(JOURS_PAR_DEFAUT - 1L)), fin);
    }

    public List<LocalDate> jours() {
        return du.datesUntil(au.plusDays(1)).toList();
    }

    public boolean contient(LocalDate jour) {
        return !jour.isBefore(du) && !jour.isAfter(au);
    }

    /** Premier instant de la fenêtre (minuit du premier jour). */
    public LocalDateTime debut() {
        return du.atStartOfDay();
    }

    /** Premier instant après la fenêtre (minuit du lendemain du dernier jour), exclu. */
    public LocalDateTime finExclue() {
        return au.plusDays(1).atStartOfDay();
    }
}
