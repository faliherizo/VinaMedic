package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Catalogue du tenant désigné pour un rôle du laboratoire ; aucun nom de catalogue n'est figé (ADR 0005). */
public record CatalogueRef(UUID valeur) {

    public CatalogueRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
