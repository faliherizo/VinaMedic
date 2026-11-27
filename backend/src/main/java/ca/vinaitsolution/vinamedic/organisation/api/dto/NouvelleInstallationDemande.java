package ca.vinaitsolution.vinamedic.organisation.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record NouvelleInstallationDemande(String code, String nom, LocalDate activeDu, UUID typeId) {
}
