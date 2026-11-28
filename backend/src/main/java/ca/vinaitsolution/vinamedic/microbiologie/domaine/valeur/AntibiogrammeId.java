package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un antibiogramme (un isolat d'un résultat de culture). */
public record AntibiogrammeId(UUID valeur) {

    public AntibiogrammeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
