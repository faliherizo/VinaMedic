package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.util.Objects;
import java.util.Optional;

/** Médecin prescripteur en types neutres (VM-18) : identifiant chez la source et nom affichable, s'il est transmis. */
public record PrescripteurVue(String identifiant, Optional<String> nom) {

    public PrescripteurVue {
        Objects.requireNonNull(identifiant, "identifiant");
        Objects.requireNonNull(nom, "nom");
    }
}
