package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Corps de {@code PUT /api/v1/microbiologie/parametres-cumul} (avec {@code If-Match}) : seuil minimal (1 à 1 000) et types de
 * spécimen de dépistage (au plus 50 valeurs du catalogue des spécimens ; absent : aucun).
 */
public record DefinitionParametresCumulDemande(Integer seuilMinimal, List<UUID> specimensDepistage) {
}
