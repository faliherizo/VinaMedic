package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Objects;
import java.util.Optional;

/**
 * Intervention listée et lieu de son usager (VM-27) : le lieu est vide si l'usager ne séjourne pas aujourd'hui dans une installation
 * de la portée de l'utilisateur, ou si le module {@code parcours} est désactivé.
 */
public record InterventionLocaliseeVue(InterventionResumeVue intervention, Optional<LieuUsagerVue> lieu) {

    public InterventionLocaliseeVue {
        Objects.requireNonNull(intervention, "intervention");
        Objects.requireNonNull(lieu, "lieu");
    }
}
