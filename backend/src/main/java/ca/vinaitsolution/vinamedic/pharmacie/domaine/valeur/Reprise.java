package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Entrée du journal des reprises (ADR 0057) : ce qui a été repris (nature, échéance), ce qui a changé (avant, après) et pourquoi,
 * par qui, quand. Elle accompagne, dans la même transaction, la réparation de l'historique qu'elle autorise.
 */
public record Reprise(NatureReprise nature, Echeance echeance, Changement changement, Trace trace) {

    /** La ligne reprise : la DDD d'une voie à une date d'effet, ou la période de surveillance de ce début (sans voie). */
    public record Echeance(Optional<VoieAdministration> voie, LocalDate date) {

        public Echeance {
            Objects.requireNonNull(voie, "voie");
            Objects.requireNonNull(date, "date");
        }
    }

    /** La DDD avant et après la reprise (après : vide pour une annulation), ou la fin programmée effacée. */
    public record Changement(Optional<DddReference> avant, Optional<DddReference> apres, Optional<LocalDate> finAvant) {

        public Changement {
            Objects.requireNonNull(avant, "avant");
            Objects.requireNonNull(apres, "apres");
            Objects.requireNonNull(finAvant, "finAvant");
        }
    }

    /** Pourquoi, par qui et quand. */
    public record Trace(MotifReprise motif, Acteur auteur, Instant le) {

        public Trace {
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(auteur, "auteur");
            Objects.requireNonNull(le, "le");
        }
    }

    public Reprise {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(echeance, "echeance");
        Objects.requireNonNull(changement, "changement");
        Objects.requireNonNull(trace, "trace");
    }
}
