package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;

public record DefinitionConnecteur(CodeConnecteur code, NomConnecteur nom) {

    public DefinitionConnecteur {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(nom, "nom");
    }
}
