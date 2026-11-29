package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Objects;
import java.util.Optional;

/**
 * Auteur d'une écriture : sujet lu en base et, une fois habillé, nom affiché ; le nom reste vide si aucun compte du tenant ne porte
 * ce sujet (le client écrit alors « une autre personne »). Seul le nom quitte l'application, jamais le sujet.
 */
public record AuteurVue(String sujet, Optional<String> nomAffiche) {

    public AuteurVue {
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(nomAffiche, "nomAffiche");
    }

    /** Auteur tel que lu, avant habillage. */
    public static AuteurVue lu(String sujet) {
        return new AuteurVue(sujet, Optional.empty());
    }

    public AuteurVue nomme(Optional<String> nom) {
        return new AuteurVue(sujet, nom);
    }
}
