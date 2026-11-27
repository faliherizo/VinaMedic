package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;

/** Valeur d'identifiant chiffrée (AES-GCM), encodée en Base64 ; illisible sans la clé du tenant. */
public record ValeurChiffree(String encodee) {

    public ValeurChiffree {
        Objects.requireNonNull(encodee, "encodee");
    }

    @Override
    public String toString() {
        return "ValeurChiffree[***]";
    }
}
