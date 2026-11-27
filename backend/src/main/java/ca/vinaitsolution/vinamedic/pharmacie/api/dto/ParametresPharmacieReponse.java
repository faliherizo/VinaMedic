package ca.vinaitsolution.vinamedic.pharmacie.api.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Paramètres de la pharmacie : catalogues désignés (absents tant que rien n'est désigné), catalogues du tenant parmi lesquels
 * choisir, et valeurs proposées des catalogues désignés (sélecteurs de voie et d'unité).
 */
public record ParametresPharmacieReponse(UUID catalogueVoiesId, UUID catalogueUnitesId, List<Catalogue> catalogues,
                                         List<Valeur> voies, List<Valeur> unites) {

    /** Catalogue du tenant proposé à la désignation. */
    public record Catalogue(UUID id, String code, Map<String, String> libelles) {
    }

    /** Valeur en vigueur d'un catalogue désigné. */
    public record Valeur(String code, Map<String, String> libelles) {
    }
}
