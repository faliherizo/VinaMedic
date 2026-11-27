package ca.vinaitsolution.vinamedic.patient.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record PatientResumeReponse(UUID id, String nom, String prenom, LocalDate dateNaissance, String etatIdentite) {
}
