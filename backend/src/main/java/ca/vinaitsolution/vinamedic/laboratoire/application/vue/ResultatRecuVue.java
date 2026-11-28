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
                              String statut, String codeSpecimen, LocalDateTime preleveLe, List<Observation> observations,
                              Demande demande) {

    /**
     * Ce que la source dit de la demande (VM-08) : code de l'analyse (OBR-4.1, vide s'il est absent) et, pour un OBR enfant,
     * l'identifiant chez la source du résultat parent (OBR-29).
     */
    public record Demande(String codeAnalyse, Optional<String> identifiantParent) {

        public static final Demande AUCUNE = new Demande("", Optional.empty());

        public Demande {
            Objects.requireNonNull(codeAnalyse, "codeAnalyse");
            Objects.requireNonNull(identifiantParent, "identifiantParent");
        }
    }

    /** Résultat sans code d'analyse ni parent transmis. */
    public ResultatRecuVue(String patientId, Optional<String> sejourId, String systemeSource, String identifiantSource,
                           String statut, String codeSpecimen, LocalDateTime preleveLe, List<Observation> observations) {
        this(patientId, sejourId, systemeSource, identifiantSource, statut, codeSpecimen, preleveLe, observations, Demande.AUCUNE);
    }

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
        Objects.requireNonNull(demande, "demande");
    }
}
