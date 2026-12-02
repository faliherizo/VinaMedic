package ca.vinaitsolution.vinamedic.rapport.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Modèle de rapport lu : code, libellés, type, filtres, regroupement, période (fixe ou glissante), version (ETag). */
public record ModeleRapportVue(UUID id, String code, Map<String, String> libelles, String type, Map<String, List<String>> filtres,
                               Optional<String> regroupement, Periode periode, long version) {

    /** Période enregistrée : fixe (du, au) ou glissante (jours). */
    public record Periode(Optional<LocalDate> du, Optional<LocalDate> au, Optional<Integer> joursGlissants) {
    }

    public ModeleRapportVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(code, "code");
        libelles = Map.copyOf(libelles);
        Objects.requireNonNull(type, "type");
        filtres = Map.copyOf(filtres);
        Objects.requireNonNull(regroupement, "regroupement");
        Objects.requireNonNull(periode, "periode");
    }
}
