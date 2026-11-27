package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;

/** Empreinte HMAC de la valeur normalisée : recherche exacte et unicité sans déchiffrer (ADR 0006). */
public record Empreinte(String encodee) {

    public Empreinte {
        Objects.requireNonNull(encodee, "encodee");
    }

    @Override
    public String toString() {
        return "Empreinte[***]";
    }
}
