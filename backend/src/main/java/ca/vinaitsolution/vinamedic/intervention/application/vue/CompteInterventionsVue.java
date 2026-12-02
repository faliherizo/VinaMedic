package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Objects;
import java.util.Optional;

/** Nombre d'interventions d'un type et d'un résultat courant (vide : en attente de réponse). */
public record CompteInterventionsVue(ValeurInterventionVue type, Optional<ValeurInterventionVue> resultat, long nombre) {

    public CompteInterventionsVue {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resultat, "resultat");
    }
}
