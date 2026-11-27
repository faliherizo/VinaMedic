package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;

/**
 * Affichage masqué d'un identifiant : longueur et derniers caractères visibles. On ne montre jamais plus de la moitié de la
 * valeur, quel que soit le paramétrage, pour qu'un identifiant court ne soit pas révélé par son masque.
 */
public record ValeurMasquee(int longueur, String suffixe) {

    static final char PUCE = '•';

    public ValeurMasquee {
        Objects.requireNonNull(suffixe, "suffixe");
        if (longueur < 1 || suffixe.length() > longueur / 2) {
            throw new IllegalArgumentException("Masque incohérent");
        }
    }

    public static ValeurMasquee de(String valeurNormalisee, int caracteresVisibles) {
        int longueur = valeurNormalisee.length();
        int visibles = Math.min(caracteresVisibles, longueur / 2);
        return new ValeurMasquee(longueur, valeurNormalisee.substring(longueur - visibles));
    }

    public String afficher() {
        return String.valueOf(PUCE).repeat(longueur - suffixe.length()) + suffixe;
    }
}
