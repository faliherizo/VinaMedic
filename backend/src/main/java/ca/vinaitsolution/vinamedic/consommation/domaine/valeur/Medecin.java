package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Médecin prescripteur d'une dose (VM-18, EF-04, EF-07) : identifiant chez la source, qui l'identifie, et nom affichable, qui ne
 * l'identifie pas (deux messages peuvent l'écrire différemment) : l'égalité ne porte que sur l'identifiant.
 */
public record Medecin(String identifiant, Optional<String> nom) {

    static final String INVALIDE = "consommation.filtre.medecin-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.-]{0,59}");

    public Medecin {
        Objects.requireNonNull(identifiant, "identifiant");
        Objects.requireNonNull(nom, "nom");
    }

    /** Identifiant recevable dans un filtre ; sinon l'erreur nomme le champ {@code medecin}. */
    public static boolean estValide(String identifiant) {
        return FORMAT.matcher(identifiant).matches();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof Medecin medecin && medecin.identifiant.equals(identifiant);
    }

    @Override
    public int hashCode() {
        return identifiant.hashCode();
    }
}
