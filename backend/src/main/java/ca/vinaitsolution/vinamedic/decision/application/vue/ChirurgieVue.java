package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Cas chirurgical lu. {@code saisiePar} : sujet tel que lu en base, remplacé par le nom affiché ({@code nommee}) avant de quitter
 * l'application ; vide si aucun compte ne porte ce sujet. {@code typeLibelles} : libellés du type au catalogue du tenant, résolus
 * par l'application (vides si le type n'y figure plus).
 */
public record ChirurgieVue(UUID id, UUID patientId, String typeChirurgie, Map<String, String> typeLibelles,
                           LocalDateTime incisionLe, LocalDateTime finLe, String source, Optional<String> saisiePar,
                           Instant saisieLe, Optional<Instant> annuleeLe, Optional<String> motifAnnulation, long version) {

    public ChirurgieVue {
        typeLibelles = Map.copyOf(typeLibelles);
    }

    public boolean estAnnulee() {
        return annuleeLe.isPresent();
    }

    public ChirurgieVue nommee(Optional<String> nom, Map<String, String> libelles) {
        return new ChirurgieVue(id, patientId, typeChirurgie, libelles, incisionLe, finLe, source, nom, saisieLe, annuleeLe,
                motifAnnulation, version);
    }
}
