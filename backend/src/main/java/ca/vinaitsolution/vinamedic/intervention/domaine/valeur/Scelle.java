package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Ce qui scelle une version signée (ADR 0054) : empreinte SHA-256 de sa forme canonique (64 caractères hexadécimaux), sceau de cette
 * empreinte (Base64), algorithme du sceau et identifiant de la clé qui l'a produit (rotation).
 */
public record Scelle(String empreinte, String sceau, String algorithme, String cle) {

    private static final Pattern EMPREINTE = Pattern.compile("[0-9a-f]{64}");

    public Scelle {
        if (empreinte == null || !EMPREINTE.matcher(empreinte).matches()) {
            throw new IllegalArgumentException("Empreinte mal formée");
        }
        Objects.requireNonNull(sceau, "sceau");
        Objects.requireNonNull(algorithme, "algorithme");
        Objects.requireNonNull(cle, "cle");
    }
}
