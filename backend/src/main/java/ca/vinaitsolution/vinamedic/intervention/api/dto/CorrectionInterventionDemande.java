package ca.vinaitsolution.vinamedic.intervention.api.dto;

/** Correction motivée : motif (obligatoire) et au moins une valeur corrigée (code de type, code de résultat, recommandation). */
public record CorrectionInterventionDemande(String motif, String type, String resultat, String recommandation) {
}
