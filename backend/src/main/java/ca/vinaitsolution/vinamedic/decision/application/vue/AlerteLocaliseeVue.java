package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.util.Objects;
import java.util.Optional;

/**
 * Alerte lue et lieu de son usager (VM-27) : le lieu est vide si l'usager ne séjourne pas aujourd'hui dans une installation de la
 * portée de l'utilisateur, ou si le module {@code parcours} est désactivé.
 */
public record AlerteLocaliseeVue(AlerteVue alerte, Optional<LieuUsagerVue> lieu) {

    public AlerteLocaliseeVue {
        Objects.requireNonNull(alerte, "alerte");
        Objects.requireNonNull(lieu, "lieu");
    }
}
