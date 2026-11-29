package ca.vinaitsolution.vinamedic.decision.application.vue;

import java.util.Map;
import java.util.Objects;

/** Type de chirurgie du catalogue désigné du tenant : code et libellés fr-CA / en-CA. */
public record TypeChirurgieVue(String code, Map<String, String> libelles) {

    public TypeChirurgieVue {
        Objects.requireNonNull(code, "code");
        libelles = Map.copyOf(libelles);
    }
}
