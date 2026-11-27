package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Catalogue du référentiel que le tenant a désigné pour un usage de la pharmacie (voies, unités). */
public record CatalogueRef(UUID valeur) {

    public CatalogueRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
