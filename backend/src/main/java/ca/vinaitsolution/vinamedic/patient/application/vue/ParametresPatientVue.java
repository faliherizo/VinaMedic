package ca.vinaitsolution.vinamedic.patient.application.vue;

import ca.vinaitsolution.vinamedic.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Catalogue des sexes désigné, catalogues à désigner et valeurs du catalogue désigné (ST-13 bis). */
public record ParametresPatientVue(Optional<UUID> catalogueSexesId, List<CatalogueVue> catalogues, List<ValeurCatalogueVue> sexes) {

    public ParametresPatientVue {
        catalogues = List.copyOf(catalogues);
        sexes = List.copyOf(sexes);
    }
}
