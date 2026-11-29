package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;

/**
 * Annotation libre d'un usager dans une liste (EF-09) : au plus {@value #LONGUEUR_MAXIMALE} caractères. Texte clinique possible :
 * jamais journalisé ni rendu par {@code toString}.
 */
public record Annotation(String texte) {

    public static final int LONGUEUR_MAXIMALE = 1_000;
    public static final String TROP_LONGUE = "suivi.liste-travail.annotation-trop-longue";

    public Annotation {
        Objects.requireNonNull(texte, "texte");
        if (texte.isBlank()) {
            throw new IllegalArgumentException("annotation vide");
        }
        if (texte.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("annotation", TROP_LONGUE);
        }
    }

    /** Annotation saisie : un texte absent, vide ou blanc n'en est pas une. */
    public static Optional<Annotation> saisie(Optional<String> texte) {
        return texte.filter(valeur -> !valeur.isBlank()).map(Annotation::new);
    }

    @Override
    public String toString() {
        return "Annotation[***]";
    }
}
