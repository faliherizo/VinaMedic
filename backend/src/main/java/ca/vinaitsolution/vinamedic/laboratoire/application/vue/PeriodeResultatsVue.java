package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Période d'une lecture du port publié {@code ResultatsPatient} (types neutres) : prélèvement {@code [debut, fin[} (horodatages
 * locaux reçus en HL7) et réception {@code [recuDebut, recuFin[} (instants : mêmes jours civils dans le fuseau de l'appelant).
 */
public record PeriodeResultatsVue(LocalDateTime debut, LocalDateTime fin, Instant recuDebut, Instant recuFin) {

    public PeriodeResultatsVue {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        Objects.requireNonNull(recuDebut, "recuDebut");
        Objects.requireNonNull(recuFin, "recuFin");
    }

    public boolean contient(LocalDateTime moment) {
        return !moment.isBefore(debut) && moment.isBefore(fin);
    }

    public boolean contientReception(Instant moment) {
        return !moment.isBefore(recuDebut) && moment.isBefore(recuFin);
    }
}
