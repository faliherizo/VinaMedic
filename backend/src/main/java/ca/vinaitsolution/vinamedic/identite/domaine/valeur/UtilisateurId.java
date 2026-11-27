package ca.vinaitsolution.vinamedic.identite.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record UtilisateurId(UUID valeur) {

    public UtilisateurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
