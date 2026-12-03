package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.util.Objects;

/** Application VinaSign du tenant (VM-13e) : serveur et identifiant client, jamais la clé privée. */
public record ApplicationVinaSignVue(String serveur, String clientId) {

    public ApplicationVinaSignVue {
        Objects.requireNonNull(serveur, "serveur");
        Objects.requireNonNull(clientId, "clientId");
    }
}
