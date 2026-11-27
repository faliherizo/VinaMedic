package ca.vinaitsolution.vinamedic.locataire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une offre du catalogue de la plateforme (MT-10 b). */
public record OffreId(UUID valeur) {

    public OffreId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
