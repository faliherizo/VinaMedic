package ca.vinaitsolution.vinamedic.laboratoire.application.vue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Résultat tel que transmis par la source, en types neutres (ST-01 bis) : patient et séjour déjà rapprochés, codes encore
 * ceux du système source, statut {@code PRELIMINAIRE}, {@code FINAL} ou {@code CORRIGE}.
 */
public record ResultatRecuVue(String patientId, Optional<String> sejourId, String systemeSource, String identifiantSource,
                              String statut, String codeSpecimen, LocalDateTime preleveLe, List<Observation> observations) {

    /** Observation codée : code d'observation (OBX-3.1), code de la valeur (OBX-5.1), unité (OBX-6.1, vide si absente ; VM-08). */
    public record Observation(String code, String valeur, String unite) {

        /** Observation sans unité (organisme). */
        public Observation(String code, String valeur) {
            this(code, valeur, "");
        }
    }

    public ResultatRecuVue {
        Objects.requireNonNull(sejourId, "sejourId");
        observations = List.copyOf(observations);
    }
}
