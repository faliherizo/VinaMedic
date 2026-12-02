package ca.vinaitsolution.vinamedic.rapport.application.vue;

import java.util.List;
import java.util.Objects;

/**
 * Tableau d'un rapport (EF-05, EF-07) : colonnes typées (code de libellé, nature) et lignes de valeurs textuelles, les nombres en
 * notation décimale neutre (point, sans séparateur de milliers). Aucune donnée nominative.
 */
public record TableauRapportVue(String type, List<Colonne> colonnes, List<List<String>> lignes, List<Synthese> syntheses) {

    public static final int LIGNES_MAXIMALES = 2000;

    /** Nature d'une colonne : libellé (texte) ou mesure (nombre). */
    public enum Nature {
        TEXTE,
        NOMBRE
    }

    /** Une colonne : code de son libellé (messages {@code rapport.colonne.<code>}) et nature. */
    public record Colonne(String code, Nature nature) {

        public Colonne {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(nature, "nature");
        }
    }

    /**
     * Synthèse du tableau (ADR 0056) : code de son libellé (messages {@code rapport.synthese.<code>}), valeur en notation décimale
     * neutre (absente : non calculable) et nombre de points sur lesquels elle porte.
     */
    public record Synthese(String code, java.util.Optional<String> valeur, int points) {

        public Synthese {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(valeur, "valeur");
        }
    }

    /** Tableau sans synthèse. */
    public TableauRapportVue(String type, List<Colonne> colonnes, List<List<String>> lignes) {
        this(type, colonnes, lignes, List.of());
    }

    public TableauRapportVue {
        Objects.requireNonNull(type, "type");
        syntheses = List.copyOf(syntheses);
        int largeur = colonnes.size();
        if (lignes.stream().anyMatch(ligne -> ligne.size() != largeur)) {
            throw new IllegalArgumentException("Ligne de largeur différente des colonnes");
        }
        colonnes = List.copyOf(colonnes);
        lignes = lignes.stream().map(List::copyOf).toList();
    }
}
