package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Entrée de l'historique telle que lue : rang, nature ({@code CONSIGNATION|SUIVI|CORRECTION}), jour, instant, auteur (sujet lu,
 * nom affiché habillé), valeurs posées et motif d'une correction.
 */
public record EntreeInterventionVue(int rang, String nature, LocalDate datee, Instant le, AuteurVue par,
                                    Optional<ValeurInterventionVue> type, Optional<ValeurInterventionVue> resultat,
                                    Optional<String> texte, Optional<String> motif) {

    public EntreeInterventionVue {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(datee, "datee");
        Objects.requireNonNull(le, "le");
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(resultat, "resultat");
        Objects.requireNonNull(texte, "texte");
        Objects.requireNonNull(motif, "motif");
    }

    public EntreeInterventionVue habiller(Optional<ValeurInterventionVue> typeHabille, Optional<ValeurInterventionVue> resultatHabille,
                                          AuteurVue auteur) {
        return new EntreeInterventionVue(rang, nature, datee, le, auteur, typeHabille, resultatHabille, texte, motif);
    }
}
