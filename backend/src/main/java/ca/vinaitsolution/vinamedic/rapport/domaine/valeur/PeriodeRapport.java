package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Période d'un rapport : du ≤ au, au plus 366 jours (bornes réelles, ADR 0055). */
public record PeriodeRapport(LocalDate du, LocalDate au) {

    public static final int JOURS_MAXIMAUX = 366;
    public static final String INVALIDE = "rapport.periode.invalide";

    public PeriodeRapport {
        if (du == null || au == null || au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= JOURS_MAXIMAUX) {
            throw ValidationEchouee.surLeChamp("periode", INVALIDE);
        }
    }

    /** Les {@code jours} derniers jours, aujourd'hui compris. */
    public static PeriodeRapport glissante(int jours, LocalDate aujourdhui) {
        Objects.requireNonNull(aujourdhui, "aujourdhui");
        if (jours < 1 || jours > JOURS_MAXIMAUX) {
            throw ValidationEchouee.surLeChamp("periode", INVALIDE);
        }
        return new PeriodeRapport(aujourdhui.minusDays(jours - 1L), aujourdhui);
    }

    /** Tranches successives de la période selon la granularité, la première et la dernière bornées par la période. */
    public List<PeriodeRapport> tranches(Granularite granularite) {
        List<PeriodeRapport> tranches = new ArrayList<>();
        LocalDate debut = du;
        while (!debut.isAfter(au)) {
            LocalDate fin = granularite.finDeTranche(debut);
            tranches.add(new PeriodeRapport(debut, fin.isAfter(au) ? au : fin));
            debut = fin.plusDays(1);
        }
        return List.copyOf(tranches);
    }
}
