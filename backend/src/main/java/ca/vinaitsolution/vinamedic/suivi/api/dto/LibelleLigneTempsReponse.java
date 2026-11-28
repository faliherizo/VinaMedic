package ca.vinaitsolution.vinamedic.suivi.api.dto;

import java.util.Map;
import java.util.UUID;

/**
 * Valeur nommée de la ligne du temps : identifiant de catalogue (null pour un antimicrobien), code, abréviation (null si aucune),
 * libellés par langue (vides si la valeur a été retirée du tenant).
 */
public record LibelleLigneTempsReponse(UUID id, String code, String abreviation, Map<String, String> libelles) {
}
