package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Résultat et l'historique complet de ses versions (la dernière est la version courante). */
public record ResultatVue(UUID id, UUID patientId, String systemeSource, String identifiantSource, List<VersionVue> versions) {

    /** Une version : numéro à partir de 1, statut, séjour éventuel, valeurs du tenant, moments. */
    public record VersionVue(int numero, String statut, Optional<UUID> sejourId, UUID typeSpecimenId, List<UUID> organismeIds,
                             LocalDateTime preleveLe, Instant recuLe) {

        public VersionVue {
            organismeIds = List.copyOf(organismeIds);
        }
    }

    public ResultatVue {
        versions = List.copyOf(versions);
    }
}
