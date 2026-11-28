package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Alerte lue (EF-11) : usager (UUID interne), règle et version qui l'ont émise, nature, priorité (code et rang), état, report,
 * motif (code et arguments), suggestion, « nouvelle du jour », instants d'émission et du dernier constat, version (ETag).
 */
public record AlerteVue(UUID id, UUID patientId, RegleResumeVue regle, int versionRegle, String strategie, String nature,
                        String prioriteCode, int prioriteRang, String etat, Optional<LocalDate> reporteeAu, String motifCode,
                        Map<String, String> motifArguments, Map<String, String> suggestion, boolean estNouvelleDuJour,
                        Instant emiseLe, Instant constateLe, long version) {

    public AlerteVue {
        motifArguments = Map.copyOf(motifArguments);
        suggestion = Map.copyOf(suggestion);
    }

    /** Règle d'une alerte : identifiant, code et libellés. */
    public record RegleResumeVue(UUID id, String code, Map<String, String> libelles) {

        public RegleResumeVue {
            libelles = Map.copyOf(libelles);
        }
    }
}
