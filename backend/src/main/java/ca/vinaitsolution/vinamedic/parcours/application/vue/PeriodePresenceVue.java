package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDate;
import java.util.UUID;

/** Installation et période (bornes incluses) d'un calcul de patients-jours ventilés (ST-16 b). */
public record PeriodePresenceVue(UUID installationId, LocalDate debut, LocalDate fin) {
}
