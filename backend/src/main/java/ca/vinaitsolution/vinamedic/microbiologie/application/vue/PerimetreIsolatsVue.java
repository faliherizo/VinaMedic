package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.util.Objects;
import java.util.Optional;

/**
 * Période de prélèvement et périmètre facultatif (installation du connecteur, type de spécimen : UUID textuels) d'une lecture des
 * isolats testés (VM-14).
 */
public record PerimetreIsolatsVue(PeriodePrelevementVue periode, Optional<String> installationId,
                                  Optional<String> typeSpecimenId) {

    public PerimetreIsolatsVue {
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(installationId, "installationId");
        Objects.requireNonNull(typeSpecimenId, "typeSpecimenId");
    }
}
