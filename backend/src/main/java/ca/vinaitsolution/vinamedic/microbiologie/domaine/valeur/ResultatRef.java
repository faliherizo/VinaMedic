package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Résultat de laboratoire (module laboratoire) dont l'antibiogramme détaille un isolat. */
public record ResultatRef(UUID valeur) {

    public ResultatRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
