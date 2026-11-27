package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import java.util.Objects;

/** Observation codée transmise par la source : code d'observation (OBX-3.1) et code de la valeur observée (OBX-5.1). */
public record ObservationRecue(String code, String valeur) {

    public ObservationRecue {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(valeur, "valeur");
    }
}
