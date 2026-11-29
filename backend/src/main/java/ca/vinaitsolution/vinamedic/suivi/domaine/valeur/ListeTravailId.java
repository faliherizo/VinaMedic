package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une liste de travail du tenant (VM-09). */
public record ListeTravailId(UUID valeur) {

    public ListeTravailId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
