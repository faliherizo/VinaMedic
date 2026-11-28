package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne de l'historique d'une alerte (ajout seul) : état atteint, instant, personne (absente : le dépistage), date de report et
 * motif d'impertinence le cas échéant.
 */
public record TransitionAlerte(EtatAlerte etat, Instant le, Optional<Acteur> par, Optional<LocalDate> reporteeAu,
                               Optional<String> motif) {

    public TransitionAlerte {
        Objects.requireNonNull(etat, "etat");
        Objects.requireNonNull(le, "le");
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(reporteeAu, "reporteeAu");
        Objects.requireNonNull(motif, "motif");
    }

    public static TransitionAlerte parLeDepistage(EtatAlerte etat, Instant le) {
        return new TransitionAlerte(etat, le, Optional.empty(), Optional.empty(), Optional.empty());
    }
}
