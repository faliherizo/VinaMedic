package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un cas chirurgical du tenant (VM-11). */
public record ChirurgieId(UUID valeur) {

    public ChirurgieId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
