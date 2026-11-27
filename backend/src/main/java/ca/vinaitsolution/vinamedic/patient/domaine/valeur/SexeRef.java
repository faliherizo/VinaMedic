package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Sexe du patient (ST-13 bis) : valeur du catalogue des sexes que le tenant a désigné, jamais une liste figée (ADR 0005). */
public record SexeRef(UUID valeur) {

    public SexeRef {
        Objects.requireNonNull(valeur, "valeur");
    }
}
