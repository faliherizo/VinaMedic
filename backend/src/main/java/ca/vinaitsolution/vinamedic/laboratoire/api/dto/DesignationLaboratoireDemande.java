package ca.vinaitsolution.vinamedic.laboratoire.api.dto;

import java.util.List;
import java.util.UUID;

/** Un catalogue absent (null) retire sa désignation ; une liste absente vaut aucune observation d'organisme. */
public record DesignationLaboratoireDemande(UUID catalogueSpecimensId, UUID catalogueOrganismesId,
                                            List<String> codesObservationOrganisme) {
}
