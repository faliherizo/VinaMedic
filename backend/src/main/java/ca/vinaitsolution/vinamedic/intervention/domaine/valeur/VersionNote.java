package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Version d'une note, en ajout seul : rang à partir de 1, contenu, auteur et instant de la rédaction. */
public record VersionNote(int no, ContenuNote contenu, Acteur par, Instant le) {

    public VersionNote {
        if (no < 1) {
            throw new IllegalArgumentException("Rang de version invalide");
        }
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
    }
}
