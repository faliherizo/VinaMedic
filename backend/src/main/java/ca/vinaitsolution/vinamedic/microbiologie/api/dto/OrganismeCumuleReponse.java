package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.Map;
import java.util.UUID;

/** Ligne d'un antibiogramme cumulé : organisme (code null et libellés vides si retiré du catalogue) et ses premiers isolats. */
public record OrganismeCumuleReponse(UUID id, String code, Map<String, String> libelles, int isolats) {
}
