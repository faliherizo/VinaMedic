package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Entrée du journal des reprises (VM-01-R, CA-4) : nature, voie et date reprises, DDD avant et après, fin programmée effacée,
 * motif, auteur et instant. L'auteur est lu en sujet puis remplacé par son nom affiché (ADR 0040 : jamais le sujet publié) ;
 * vide si aucun compte du tenant ne porte ce sujet.
 */
public record RepriseVue(String nature, Optional<String> voie, LocalDate date, Changement changement, Trace trace) {

    /** DDD avant et après (après : vide pour une annulation) et fin effacée d'un retrait annulé. */
    public record Changement(Optional<DddVue> avant, Optional<DddVue> apres, Optional<LocalDate> finAvant) {
    }

    /** Pourquoi, par qui, quand. */
    public record Trace(String motif, Optional<String> auteur, Instant le) {
    }

    /** La même entrée, l'auteur nommé. */
    public RepriseVue nommee(Optional<String> nom) {
        return new RepriseVue(nature, voie, date, changement, new Trace(trace.motif(), nom, trace.le()));
    }
}
