package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;

/** Message d'un lot : contenu HL7 et son identifiant de contrôle (MSH-10), seul repère conservé dans le rapport. */
public record MessageLot(String contenu, String controle) {

    public MessageLot {
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(controle, "controle");
    }

    @Override
    public String toString() {
        return "MessageLot[controle=" + controle + ", contenu=***]";
    }
}
