package ca.vinaitsolution.vinamedic.consommation.application.vue;

import java.util.Objects;
import java.util.Optional;

/** Médecin prescripteur d'une ligne ventilée (VM-18) : identifiant chez la source et nom transmis, s'il l'est. */
public record MedecinConsommationVue(String identifiant, Optional<String> nom) {

    public MedecinConsommationVue {
        Objects.requireNonNull(identifiant, "identifiant");
        Objects.requireNonNull(nom, "nom");
    }
}
