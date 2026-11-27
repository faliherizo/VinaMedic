package ca.vinaitsolution.vinamedic.parcours.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Valeur d'un axe de ventilation pour un séjour (ST-16 b) : clé stable (système source et code), code reçu, nom reçu (médecin) et
 * libellés par langue de la correspondance en vigueur (spécialité ; vides : non traduit).
 */
public record ValeurAxeVue(String cle, String code, Optional<String> nom, Map<String, String> libelles) {

    public ValeurAxeVue {
        Objects.requireNonNull(cle, "cle");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(nom, "nom");
        libelles = Map.copyOf(libelles);
    }
}
