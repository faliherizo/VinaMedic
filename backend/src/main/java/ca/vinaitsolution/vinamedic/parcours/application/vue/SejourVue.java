package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Séjour avec sa chronologie complète (ST-04) : annulations comprises, état calculé sur les mouvements effectifs. */
public record SejourVue(UUID id, UUID installationId, String numeroVisite, LocalDateTime admisLe, Etat etat,
                        List<MouvementVue> mouvements, CliniqueVue clinique) {

    public SejourVue {
        mouvements = List.copyOf(mouvements);
    }

    /** Sortie effective et unité courante (vide après la sortie). */
    public record Etat(Optional<LocalDateTime> sortiLe, Optional<UUID> uniteCourante) {
    }

    public record MouvementVue(UUID uniteId, LocalDateTime debut, String nature, Optional<LocalDateTime> annuleLe) {
    }

    /** Séjour dont le contexte clinique porte désormais ces libellés (ST-16 a, traduction à la lecture). */
    public SejourVue avecClinique(CliniqueVue traduite) {
        return new SejourVue(id, installationId, numeroVisite, admisLe, etat, mouvements, traduite);
    }
}
