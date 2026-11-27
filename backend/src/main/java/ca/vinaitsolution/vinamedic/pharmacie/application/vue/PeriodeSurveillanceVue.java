package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.time.LocalDate;
import java.util.Optional;

/** Période de surveillance : début inclus, fin exclue ; sans fin, elle est en cours. */
public record PeriodeSurveillanceVue(LocalDate debut, Optional<LocalDate> fin) {
}
