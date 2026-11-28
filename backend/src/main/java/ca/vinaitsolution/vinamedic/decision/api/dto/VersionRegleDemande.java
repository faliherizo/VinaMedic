package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.LocalDate;
import java.util.Map;

/**
 * Contenu d'un brouillon : stratégie, paramètres (nom → valeur texte), code de priorité, date d'effet (aujourd'hui au plus tôt),
 * suggestion (fr-CA obligatoire, en-CA facultatif), délai de réarmement (0 à 365 jours), activité (absente : active).
 */
public record VersionRegleDemande(String strategie, Map<String, String> parametres, String priorite, LocalDate effetDu,
                                  Map<String, String> suggestion, Integer delaiRearmementJours, Boolean estActive) {
}
