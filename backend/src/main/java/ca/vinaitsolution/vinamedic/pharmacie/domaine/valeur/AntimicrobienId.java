package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant technique d'un antimicrobien du tenant. */
public record AntimicrobienId(UUID valeur) {

    public AntimicrobienId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
