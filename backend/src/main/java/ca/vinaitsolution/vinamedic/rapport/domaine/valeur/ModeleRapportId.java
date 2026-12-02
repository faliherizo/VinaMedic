package ca.vinaitsolution.vinamedic.rapport.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un modèle de rapport (VM-15). */
public record ModeleRapportId(UUID valeur) {

    public ModeleRapportId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
