package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Règle lue avec toutes ses versions, par numéro croissant, et sa version d'agrégat (ETag). */
public record RegleVue(UUID id, String code, Map<String, String> libelles, long version, List<VersionRegleVue> versions) {

    public RegleVue {
        libelles = Map.copyOf(libelles);
        versions = List.copyOf(versions);
    }
}
