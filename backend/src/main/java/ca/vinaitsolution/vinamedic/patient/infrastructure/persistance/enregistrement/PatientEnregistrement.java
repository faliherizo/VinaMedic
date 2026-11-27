package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.enregistrement;

import java.time.LocalDate;
import java.util.UUID;

/** Forme persistée d'une ligne de {@code patient.patient}. */
public record PatientEnregistrement(UUID locataireId, UUID id, String nom, String prenom, String nomNormalise,
                                    LocalDate dateNaissance, String etatIdentite, UUID sexeId) {
}
