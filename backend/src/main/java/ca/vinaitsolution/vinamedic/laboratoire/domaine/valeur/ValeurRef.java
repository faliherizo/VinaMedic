package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Valeur d'un catalogue du tenant (type de spécimen, organisme), par son identifiant seulement. */
public record ValeurRef(UUID valeur) {

    public ValeurRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
