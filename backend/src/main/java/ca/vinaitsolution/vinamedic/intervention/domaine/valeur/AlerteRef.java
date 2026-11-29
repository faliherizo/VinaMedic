package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Alerte du module decision à laquelle répond l'intervention : UUID neutre, jamais l'agrégat d'un autre module. */
public record AlerteRef(UUID valeur) {

    public AlerteRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
