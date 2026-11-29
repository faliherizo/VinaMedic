package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Intervention listée : état courant (résultat {@code null} : en attente de réponse), consignation (nom de l'auteur, {@code null} si aucun
 * compte ne porte son sujet), dernier suivi, nombre d'entrées, version.
 */
public record InterventionResumeReponse(UUID id, UUID patientId, UUID alerteId, LocalDate du, ValeurInterventionReponse type,
                                        ValeurInterventionReponse resultat, String recommandation, Instant consigneeLe,
                                        String consigneePar, LocalDate dernierSuiviDu, int entrees, long version) {
}
