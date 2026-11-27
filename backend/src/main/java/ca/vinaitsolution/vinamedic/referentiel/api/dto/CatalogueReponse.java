package ca.vinaitsolution.vinamedic.referentiel.api.dto;

import java.util.Map;
import java.util.UUID;

public record CatalogueReponse(UUID id, String code, Map<String, String> libelles, long version) {
}
