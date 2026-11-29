package ca.vinaitsolution.vinamedic.suivi.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Suivi d'un usager (EF-17) : responsable (nom affiché), est-ce la personne qui lit, depuis quand, version (ETag) ; vide si aucun. */
public record SuiviUsagerVue(boolean estSuivi, Optional<String> responsable, boolean estMoi, Optional<Instant> depuis,
                             Optional<Long> version) {

    public static final SuiviUsagerVue AUCUN = new SuiviUsagerVue(false, Optional.empty(), false, Optional.empty(), Optional.empty());

    public SuiviUsagerVue {
        Objects.requireNonNull(responsable, "responsable");
        Objects.requireNonNull(depuis, "depuis");
        Objects.requireNonNull(version, "version");
    }
}
