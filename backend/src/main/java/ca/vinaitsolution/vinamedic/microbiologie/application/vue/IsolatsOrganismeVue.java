package ca.vinaitsolution.vinamedic.microbiologie.application.vue;

import java.util.Map;
import java.util.Objects;

/** Premiers isolats d'un organisme sur une période et un périmètre (VM-16) : organisme (UUID textuel), libellés, nombre. */
public record IsolatsOrganismeVue(String organisme, Map<String, String> libelles, int isolats) {

    public IsolatsOrganismeVue {
        Objects.requireNonNull(organisme, "organisme");
        libelles = Map.copyOf(libelles);
    }
}
