package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Personne qui a rédigé ou décidé une version de règle, et l'instant (fourni par l'horloge). */
public record Signature(Acteur par, Instant le) {

    public Signature {
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
    }
}
