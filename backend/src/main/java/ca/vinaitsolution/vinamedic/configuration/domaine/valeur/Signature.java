package ca.vinaitsolution.vinamedic.configuration.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Qui a rédigé ou publié une version, et quand. */
public record Signature(Acteur acteur, Instant le) {

    public Signature {
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(le, "le");
    }
}
