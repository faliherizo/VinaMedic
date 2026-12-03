package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Dépôt lu (VM-13c) : note, version déposée et version remplacée, stratégie, statut, tentatives, dernier motif d'échec (code), création
 * et dernier traitement. Aucune donnée de l'usager.
 */
public record DepotVue(UUID id, UUID note, int version, Optional<Integer> remplacee, String strategie, Etat etat) {

    /** Statut, tentatives, motif, instants. */
    public record Etat(String statut, int tentatives, Optional<String> motif, Instant cree, Optional<Instant> traite) {

        public Etat {
            Objects.requireNonNull(statut, "statut");
            Objects.requireNonNull(motif, "motif");
            Objects.requireNonNull(cree, "cree");
            Objects.requireNonNull(traite, "traite");
        }
    }

    public DepotVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(note, "note");
        Objects.requireNonNull(remplacee, "remplacee");
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(etat, "etat");
    }
}
