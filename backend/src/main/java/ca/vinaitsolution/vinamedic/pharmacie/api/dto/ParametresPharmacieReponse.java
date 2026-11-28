package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Paramètres de la pharmacie : catalogues désignés (absents tant que rien n'est désigné), catalogues du tenant parmi lesquels
 * choisir, valeurs proposées des catalogues désignés (sélecteurs de voie et d'unité) et version courante (If-Match, ADR 0040).
 * Les types imbriqués portent un nom de schéma propre : deux schémas de même nom se fondraient dans le contrat OpenAPI.
 */
public record ParametresPharmacieReponse(UUID catalogueVoiesId, UUID catalogueUnitesId, UUID catalogueMedicamentsId,
                                         List<CatalogueDesignable> catalogues,
                                         List<ValeurDesignee> voies, List<ValeurDesignee> unites, long version) {

    /** Catalogue du tenant proposé à la désignation. */
    @Schema(name = "CatalogueDesignablePharmacie")
    public record CatalogueDesignable(UUID id, String code, Map<String, String> libelles) {
    }

    /** Valeur en vigueur d'un catalogue désigné. */
    @Schema(name = "ValeurDesigneePharmacie")
    public record ValeurDesignee(String code, Map<String, String> libelles) {
    }
}
