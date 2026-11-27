package ca.vinaitsolution.vinamedic.identite.domaine.valeur;

import java.util.Objects;

/**
 * Ce dont on compte les demandes (API4:2023) : une origine réseau, une organisation ou les liens émis pour un compte. Chaque portée a
 * son propre quota, réglé par l'exploitation.
 */
public record CleDebit(Portee portee, String valeur) {

    /** Portées comptées séparément. */
    public enum Portee {
        ORIGINE,
        ORGANISATION,
        LIENS_DU_COMPTE
    }

    public CleDebit {
        Objects.requireNonNull(portee, "portee");
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("clé de débit vide");
        }
    }

    @Override
    public String toString() {
        return "CleDebit[" + portee + "]";
    }
}
