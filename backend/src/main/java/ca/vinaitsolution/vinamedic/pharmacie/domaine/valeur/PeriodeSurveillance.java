package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Période où la molécule est sous surveillance : du début inclus à la fin exclue (en cours tant qu'elle n'est pas close). */
public record PeriodeSurveillance(LocalDate debut, Optional<LocalDate> fin) {

    public PeriodeSurveillance {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
    }

    public static PeriodeSurveillance ouverteLe(LocalDate debut) {
        return new PeriodeSurveillance(debut, Optional.empty());
    }

    public boolean estEnCours() {
        return fin.isEmpty();
    }

    public boolean contient(LocalDate jour) {
        return !jour.isBefore(debut) && fin.map(jour::isBefore).orElse(true);
    }

    public PeriodeSurveillance closeLe(LocalDate date) {
        return new PeriodeSurveillance(debut, Optional.of(date));
    }
}
