package ca.vinaitsolution.vinamedic.intervention.api.dto;

import java.util.UUID;

/**
 * Intervention à consigner : usager (obligatoire), alerte à laquelle elle répond (facultative ; {@code If-Match} porte alors la
 * version lue de l'alerte), code de type, recommandation, code de résultat déjà connu (facultatif).
 */
public record NouvelleInterventionDemande(UUID patientId, UUID alerteId, String type, String recommandation, String resultat) {
}
