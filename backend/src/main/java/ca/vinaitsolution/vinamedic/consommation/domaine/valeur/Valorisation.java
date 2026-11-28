package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Nombre de DDD d'une administration, ou le motif qui l'exclut du numérateur DDD (jamais les deux). */
public record Valorisation(Optional<BigDecimal> nombre, Optional<MotifNonCalculable> motif) {

    public Valorisation {
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(motif, "motif");
        if (nombre.isPresent() == motif.isPresent()) {
            throw new IllegalArgumentException("nombre ou motif");
        }
    }

    public static Valorisation de(BigDecimal nombre) {
        return new Valorisation(Optional.of(nombre), Optional.empty());
    }

    public static Valorisation sans(MotifNonCalculable motif) {
        return new Valorisation(Optional.empty(), Optional.of(motif));
    }
}
