package ca.vinaitsolution.vinamedic.referentiel.application.vue;

import java.util.Map;
import java.util.UUID;

public record CatalogueVue(UUID id, String code, Map<String, String> libelles) {

    public CatalogueVue {
        libelles = Map.copyOf(libelles);
    }
}
