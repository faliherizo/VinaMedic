package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.SensibiliteEnDouble;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Version reçue d'un antibiogramme, jamais modifiée (ADR 0043) : numéro, statut, constats et instant de réception. Les références
 * (organisme, spécimen, séjour) sont des valeurs d'autres modules, conservées comme identités. Une version {@code RETIRE} (isolat
 * que la culture ne déclare plus) n'a aucune ligne ; toute autre en a au moins une.
 */
public record VersionAntibiogramme(int numero, StatutAntibiogramme statut, Constats constats, Instant recuLe) {

    public static final int SENSIBILITES_MAXIMALES = 200;

    /**
     * Ce que la version établit : organisme isolé, prélèvement et lignes de sensibilité, au plus une par couple (antimicrobien,
     * méthode) : une même molécule testée par CMI et par diffusion fait deux lignes, la même deux fois est en double.
     */
    public record Constats(UUID organisme, UUID typeSpecimen, Optional<UUID> sejour, LocalDateTime preleveLe,
                           List<Sensibilite> sensibilites) {

        public Constats {
            Objects.requireNonNull(organisme, "organisme");
            Objects.requireNonNull(typeSpecimen, "typeSpecimen");
            Objects.requireNonNull(sejour, "sejour");
            Objects.requireNonNull(preleveLe, "preleveLe");
            sensibilites = List.copyOf(sensibilites);
            if (sensibilites.size() > SENSIBILITES_MAXIMALES) {
                throw new IllegalArgumentException("Un antibiogramme compte au plus 200 lignes");
            }
            long distinctes = sensibilites.stream().map(ligne -> List.of(ligne.antimicrobien(), ligne.methode())).distinct().count();
            if (distinctes != sensibilites.size()) {
                throw new SensibiliteEnDouble();
            }
        }

        /** Mêmes constats, à l'ordre des lignes près (un renvoi peut les réordonner). */
        public boolean estEquivalentA(Constats autres) {
            return organisme.equals(autres.organisme) && typeSpecimen.equals(autres.typeSpecimen) && sejour.equals(autres.sejour)
                    && preleveLe.equals(autres.preleveLe) && new HashSet<>(sensibilites).equals(new HashSet<>(autres.sensibilites));
        }

        /** Les constats d'un isolat retiré : mêmes références, aucune ligne. */
        public Constats sansLigne() {
            return new Constats(organisme, typeSpecimen, sejour, preleveLe, List.of());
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
        if (constats.sensibilites().isEmpty() != (statut == StatutAntibiogramme.RETIRE)) {
            throw new IllegalArgumentException("Seule une version de retrait est sans ligne");
        }
    }

    /** Même statut et mêmes constats, à l'ordre des lignes près : un renvoi sans changement, qui n'ajoute pas de version. */
    public boolean aLeMemeContenu(Reception reception) {
        return statut == reception.statut() && constats.estEquivalentA(reception.constats());
    }
}
