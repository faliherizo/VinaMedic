package ca.vinaitsolution.vinamedic.laboratoire.api.dto;

import java.util.List;
import java.util.UUID;

/** Les identifiants de catalogue sont absents (null) tant que le tenant n'a rien désigné. */
public record ParametresLaboratoireReponse(UUID catalogueSpecimensId, UUID catalogueOrganismesId,
                                           List<String> codesObservationOrganisme,
                                           List<CatalogueLaboratoireReponse> catalogues) {
}
