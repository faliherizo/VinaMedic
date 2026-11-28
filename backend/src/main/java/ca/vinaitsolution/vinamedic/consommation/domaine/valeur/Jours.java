package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;

/** Intervalle de jours inclus, du premier au dernier. */
public record Jours(LocalDate du, LocalDate au) {

    public Jours {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        if (au.isBefore(du)) {
            throw new IllegalArgumentException("au");
        }
    }

    public boolean contient(LocalDate jour) {
        return !jour.isBefore(du) && !jour.isAfter(au);
    }
}
