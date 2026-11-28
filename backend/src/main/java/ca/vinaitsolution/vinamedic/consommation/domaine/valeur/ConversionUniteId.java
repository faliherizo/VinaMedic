package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une conversion d'unités du tenant. */
public record ConversionUniteId(UUID valeur) {

    public ConversionUniteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
