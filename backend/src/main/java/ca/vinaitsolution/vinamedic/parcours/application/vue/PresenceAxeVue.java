package ca.vinaitsolution.vinamedic.parcours.application.vue;

/** Patients-jours des séjours portant une valeur d'axe (ST-16 b, règle 9 : mêmes conventions que ST-03 bis). */
public record PresenceAxeVue(ValeurAxeVue valeur, long patientsJours) {
}
