package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Désignations du tenant et catalogues parmi lesquels choisir (référentiel borné). */
public record ParametresLaboratoireVue(Optional<UUID> catalogueSpecimensId, Optional<UUID> catalogueOrganismesId,
                                       List<String> codesObservationOrganisme, List<CatalogueVue> catalogues) {

    public ParametresLaboratoireVue {
        codesObservationOrganisme = List.copyOf(codesObservationOrganisme);
        catalogues = List.copyOf(catalogues);
    }
}
