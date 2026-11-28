package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Période de lecture, jours inclus, chaque borne facultative ; années bornées à [1800, 2200] (écart E-08 du pentest : aucune
 * date extrême ne parvient à la base) et fin jamais antérieure au début.
 */
public record PeriodeJours(Optional<LocalDate> du, Optional<LocalDate> au) {

    public static final PeriodeJours TOUTE = new PeriodeJours(Optional.empty(), Optional.empty());
    public static final String DATE_INVALIDE = "pharmacie.administration.date-invalide";
    public static final String PERIODE_INVALIDE = "pharmacie.administration.periode-invalide";
    static final int ANNEE_MINIMALE = 1800;
    static final int ANNEE_MAXIMALE = 2200;

    public PeriodeJours {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        if (du.filter(PeriodeJours::horsBornes).isPresent()) {
            throw ValidationEchouee.surLeChamp("du", DATE_INVALIDE);
        }
        if (au.filter(PeriodeJours::horsBornes).isPresent()) {
            throw ValidationEchouee.surLeChamp("au", DATE_INVALIDE);
        }
        if (du.isPresent() && au.isPresent() && au.get().isBefore(du.get())) {
            throw ValidationEchouee.surLeChamp("au", PERIODE_INVALIDE);
        }
    }

    /** Premier jour lu : le début donné, à défaut la borne minimale admise. */
    public LocalDate premierJour() {
        return du.orElse(LocalDate.of(ANNEE_MINIMALE, 1, 1));
    }

    /** Dernier jour lu (inclus) : la fin donnée, à défaut la borne maximale admise. */
    public LocalDate dernierJour() {
        return au.orElse(LocalDate.of(ANNEE_MAXIMALE, 12, 31));
    }

    private static boolean horsBornes(LocalDate jour) {
        return jour.getYear() < ANNEE_MINIMALE || jour.getYear() > ANNEE_MAXIMALE;
    }
}
