package ca.vinaitsolution.vinamedic.laboratoire.api.dto;

import java.util.Map;
import java.util.UUID;

public record CatalogueLaboratoireReponse(UUID id, String code, Map<String, String> libelles) {
}
