package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.List;
import java.util.Objects;
import java.util.SortedSet;
import java.util.TreeSet;

/** Résultat d'un calcul : jours-présence de la population, total, lignes ventilées (ordonnées) et administrations signalées. */
public record ResultatConsommation(long joursPresence, Indicateurs total, List<Ligne> lignes, List<NonCalculable> nonCalculables) {

    public ResultatConsommation {
        Objects.requireNonNull(total, "total");
        lignes = List.copyOf(lignes);
        nonCalculables = List.copyOf(nonCalculables);
    }

    /** Une ligne : clé des axes, jours-présence de sa population, indicateurs. */
    public record Ligne(CleLigne cle, long joursPresence, Indicateurs indicateurs) {

        public Ligne {
            Objects.requireNonNull(cle, "cle");
            Objects.requireNonNull(indicateurs, "indicateurs");
        }
    }

    /** Administrations d'un motif, comptées à part et signalées avec les molécules en cause (jamais ignorées en silence). */
    public record NonCalculable(MotifNonCalculable motif, long administrations, SortedSet<String> molecules) {

        public NonCalculable {
            Objects.requireNonNull(motif, "motif");
            molecules = new TreeSet<>(molecules);
        }

        @Override
        public SortedSet<String> molecules() {
            return new TreeSet<>(molecules);
        }
    }
}
