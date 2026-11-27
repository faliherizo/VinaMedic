package ca.vinaitsolution.vinamedic.patient.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PatientReponse(UUID id, String nom, String prenom, LocalDate dateNaissance, String etatIdentite,
                             List<IdentifiantMasqueReponse> identifiants, UUID sexeId) {
}
