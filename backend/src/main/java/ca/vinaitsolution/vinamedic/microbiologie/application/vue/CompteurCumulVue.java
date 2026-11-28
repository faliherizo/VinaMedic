package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.util.Objects;
import java.util.UUID;

/**
 * Compteur lu d'un antibiogramme cumulé : organisme, nombre de ses premiers isolats, antimicrobien (code du référentiel) et
 * premiers isolats testés par interprétation retenue.
 */
public record CompteurCumulVue(UUID organisme, int isolatsOrganisme, String antimicrobien, int sensibles, int intermediaires,
                               int resistants) {

    public CompteurCumulVue {
        Objects.requireNonNull(organisme, "organisme");
        Objects.requireNonNull(antimicrobien, "antimicrobien");
    }
}
