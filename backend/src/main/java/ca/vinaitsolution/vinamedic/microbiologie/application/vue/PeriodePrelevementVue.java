package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.time.LocalDateTime;
import java.util.Objects;

/** Période de prélèvement {@code [debut, fin[} d'une lecture du port publié. */
public record PeriodePrelevementVue(LocalDateTime debut, LocalDateTime fin) {

    public PeriodePrelevementVue {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
    }
}
