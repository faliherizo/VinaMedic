package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Référence logique vers un type d'identifiant du module referentiel (pas de clé étrangère entre modules). */
public record TypeIdentifiantRef(UUID valeur) {

    public TypeIdentifiantRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
