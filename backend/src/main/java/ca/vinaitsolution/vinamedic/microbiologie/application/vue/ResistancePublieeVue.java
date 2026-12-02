package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Profil de résistance publié (VM-15) : organisme (libellés), antimicrobien (code, libellés), S, I, R des premiers isolats testés et
 * pourcentage sensible, absent sous le seuil minimal (VM-14).
 */
public record ResistancePublieeVue(Map<String, String> organisme, String antimicrobien, Map<String, String> libellesAntimicrobien,
                                   Comptes comptes, Optional<BigDecimal> pourcentageSensible) {

    /** Premiers isolats sensibles, intermédiaires, résistants. */
    public record Comptes(int sensibles, int intermediaires, int resistants) {
    }

    public ResistancePublieeVue {
        organisme = Map.copyOf(organisme);
        Objects.requireNonNull(antimicrobien, "antimicrobien");
        libellesAntimicrobien = Map.copyOf(libellesAntimicrobien);
        Objects.requireNonNull(comptes, "comptes");
        Objects.requireNonNull(pourcentageSensible, "pourcentageSensible");
    }
}
