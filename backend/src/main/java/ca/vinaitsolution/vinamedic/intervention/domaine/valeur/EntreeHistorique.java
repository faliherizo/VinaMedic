package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Entrée de l'historique d'une intervention (ajout seul) : rang, nature, jour (de l'intervention ou du suivi), écriture (instant,
 * auteur), valeurs qu'elle pose et motif d'une correction.
 */
public record EntreeHistorique(int rang, NatureEntree nature, LocalDate datee, Ecriture ecriture, Valeurs valeurs,
                               Optional<Texte> motif) {

    /** Qui a écrit l'entrée, et quand. */
    public record Ecriture(Instant le, Acteur par) {

        public Ecriture {
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(par, "par");
        }
    }

    /** Valeurs posées par l'entrée (texte : recommandation ou commentaire) ; une valeur absente laisse l'état courant inchangé. */
    public record Valeurs(Optional<CodeValeur> type, Optional<CodeValeur> resultat, Optional<Texte> texte) {

        public Valeurs {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(resultat, "resultat");
            Objects.requireNonNull(texte, "texte");
        }
    }

    public EntreeHistorique {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(datee, "datee");
        Objects.requireNonNull(ecriture, "ecriture");
        Objects.requireNonNull(valeurs, "valeurs");
        Objects.requireNonNull(motif, "motif");
        if (rang < 1) {
            throw new IllegalArgumentException("Rang d'entrée invalide");
        }
    }
}
