package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Période enregistrée dans un modèle (EF-05) : fixe (du, au) ou glissante (les N derniers jours au moment de l'exécution) ; jamais
 * les deux.
 */
public record PeriodeModele(Optional<PeriodeRapport> fixe, Optional<Integer> joursGlissants) {

    public PeriodeModele {
        Objects.requireNonNull(fixe, "fixe");
        Objects.requireNonNull(joursGlissants, "joursGlissants");
        if (fixe.isPresent() == joursGlissants.isPresent()) {
            throw ValidationEchouee.surLeChamp("periode", PeriodeRapport.INVALIDE);
        }
        joursGlissants.ifPresent(jours -> PeriodeRapport.glissante(jours, LocalDate.EPOCH));
    }

    public static PeriodeModele fixe(PeriodeRapport periode) {
        return new PeriodeModele(Optional.of(periode), Optional.empty());
    }

    public static PeriodeModele glissante(int jours) {
        return new PeriodeModele(Optional.empty(), Optional.of(jours));
    }

    /** Période effective à l'exécution. */
    public PeriodeRapport resoudre(LocalDate aujourdhui) {
        return fixe.orElseGet(() -> PeriodeRapport.glissante(joursGlissants.orElseThrow(), aujourdhui));
    }
}
