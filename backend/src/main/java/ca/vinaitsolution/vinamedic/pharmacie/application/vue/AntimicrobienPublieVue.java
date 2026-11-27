package ca.vinaitsolution.vinamedic.pharmacie.application.vue;

import java.util.Map;
import java.util.UUID;

/** Antimicrobien tel que le publie le port {@code ReferentielAntimicrobiens} aux autres modules (types neutres). */
public record AntimicrobienPublieVue(UUID id, String code, Map<String, String> libelles, String abreviation, String codeAtc,
                                     String classeAtc) {

    public AntimicrobienPublieVue {
        libelles = Map.copyOf(libelles);
    }
}
