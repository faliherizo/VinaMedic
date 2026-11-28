package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Version reçue d'un antibiogramme, jamais modifiée (ADR 0043) : numéro, statut, constats et instant de réception. Les références
 * (organisme, spécimen, séjour) sont des valeurs d'autres modules, conservées comme identités.
 */
public record VersionAntibiogramme(int numero, StatutAntibiogramme statut, Constats constats, Instant recuLe) {

    public static final int SENSIBILITES_MAXIMALES = 200;

    /** Ce que la version établit : organisme isolé, prélèvement et lignes de sensibilité. */
    public record Constats(UUID organisme, UUID typeSpecimen, Optional<UUID> sejour, LocalDateTime preleveLe,
                           List<Sensibilite> sensibilites) {

        public Constats {
            Objects.requireNonNull(organisme, "organisme");
            Objects.requireNonNull(typeSpecimen, "typeSpecimen");
            Objects.requireNonNull(sejour, "sejour");
            Objects.requireNonNull(preleveLe, "preleveLe");
            sensibilites = List.copyOf(sensibilites);
            if (sensibilites.isEmpty() || sensibilites.size() > SENSIBILITES_MAXIMALES) {
                throw new IllegalArgumentException("Un antibiogramme compte de 1 à 200 lignes");
            }
        }
    }

    /** Ce qu'apporte une réception : statut transmis, constats traduits, instant de réception. */
    public record Reception(StatutAntibiogramme statut, Constats constats, Instant recuLe) {

        public Reception {
            Objects.requireNonNull(statut, "statut");
            Objects.requireNonNull(constats, "constats");
            Objects.requireNonNull(recuLe, "recuLe");
        }
    }

    public VersionAntibiogramme {
        Objects.requireNonNull(statut, "statut");
        Objects.requireNonNull(constats, "constats");
        Objects.requireNonNull(recuLe, "recuLe");
        if (numero < 1) {
            throw new IllegalArgumentException("Le numéro de version commence à 1");
        }
    }

    /** Même statut et mêmes constats : un renvoi sans changement, qui n'ajoute pas de version. */
    public boolean aLeMemeContenu(Reception reception) {
        return statut == reception.statut() && constats.equals(reception.constats());
    }
}
