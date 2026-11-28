package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.time.LocalDateTime;
import java.util.Objects;

/** Période de prélèvement {@code [debut, fin[} d'une lecture du port publié {@code ResultatsPatient} (types neutres). */
public record PeriodeResultatsVue(LocalDateTime debut, LocalDateTime fin) {

    public PeriodeResultatsVue {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
    }

    public boolean contient(LocalDateTime moment) {
        return !moment.isBefore(debut) && moment.isBefore(fin);
    }
}
