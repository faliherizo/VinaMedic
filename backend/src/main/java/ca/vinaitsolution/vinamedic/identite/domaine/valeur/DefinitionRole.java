package ca.vinaitsolution.vinamedic.identite.domaine.valeur;

import java.util.Objects;

public record DefinitionRole(CodeRole code, NomRole nom) {

    public DefinitionRole {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(nom, "nom");
    }
}
