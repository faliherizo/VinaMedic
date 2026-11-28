package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Filtres d'un antibiogramme cumulé, en paramètres de requête répétables (EF-04 : l'URL de l'écran porte les mêmes). Reçus en
 * texte puis lus par {@code FiltresCumulTraducteur}, qui nomme le paramètre fautif (400) ; un filtre absent ne filtre pas.
 */
public record FiltresCumulDemande(
        @Schema(description = "Premier jour de la période (AAAA-MM-JJ), obligatoire", example = "2026-01-01") String du,
        @Schema(description = "Dernier jour de la période, inclus, obligatoire", example = "2026-06-30") String au,
        @Schema(description = "Installations (UUID), au plus 50") List<String> installation,
        @Schema(description = "Unités où se trouvait l'usager au prélèvement (UUID), au plus 50") List<String> unite,
        @Schema(description = "Types de spécimen (UUID), au plus 50") List<String> typeSpecimen,
        @Schema(description = "Organismes (UUID), au plus 50") List<String> organisme,
        @Schema(description = "Codes d'antimicrobien du référentiel, au plus 50") List<String> antimicrobien,
        @Schema(description = "Classes ATC (préfixe du code ATC, ex. J01D), au plus 50") List<String> classeAtc) {
}
