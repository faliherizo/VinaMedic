package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Administration en vigueur lue de la pharmacie (VM-04), telle que le calcul la consomme ; médecin prescripteur (VM-18). */
public record Dose(UUID patient, Optional<UUID> sejour, Produit produit, LocalDateTime instant, Optional<Medecin> medecin) {

    public Dose {
        Objects.requireNonNull(patient, "patient");
        Objects.requireNonNull(sejour, "sejour");
        Objects.requireNonNull(produit, "produit");
        Objects.requireNonNull(instant, "instant");
        Objects.requireNonNull(medecin, "medecin");
    }

    /** Dose sans médecin prescripteur transmis (messages reçus avant VM-18, sources qui ne le transmettent pas). */
    public Dose(UUID patient, Optional<UUID> sejour, Produit produit, LocalDateTime instant) {
        this(patient, sejour, produit, instant, Optional.empty());
    }

    /** Jour de l'administration (heure locale de l'établissement) : celui où s'apprécie la DDD en vigueur. */
    public LocalDate jour() {
        return instant.toLocalDate();
    }

    public String molecule() {
        return produit.molecule();
    }

    public String voie() {
        return produit.voie();
    }

    /** Ce qui a été administré : molécule, voie, quantité et unité. */
    public record Produit(String molecule, String voie, BigDecimal quantite, String unite) {

        public Produit {
            Objects.requireNonNull(molecule, "molecule");
            Objects.requireNonNull(voie, "voie");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(unite, "unite");
        }
    }
}
