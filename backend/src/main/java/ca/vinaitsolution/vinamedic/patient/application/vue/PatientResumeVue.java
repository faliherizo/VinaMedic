package ca.vinaitsolution.vinamedic.patient.application.vue;

import java.time.LocalDate;
import java.util.UUID;

/** Ligne du résultat de recherche (UI-31). */
public record PatientResumeVue(UUID id, String nom, String prenom, LocalDate dateNaissance, String etatIdentite) {
}
