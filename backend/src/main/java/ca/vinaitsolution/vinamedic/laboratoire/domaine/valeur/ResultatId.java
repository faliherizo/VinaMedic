package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un résultat de laboratoire dans le tenant. */
public record ResultatId(UUID valeur) {

    public ResultatId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
