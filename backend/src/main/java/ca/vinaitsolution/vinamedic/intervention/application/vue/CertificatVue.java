package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.time.Instant;
import java.util.Objects;

/** Certificat de l'établissement déclaré pour le tenant (VM-13d) : sujet, émetteur, période de validité, empreinte (identifiant). */
public record CertificatVue(String sujet, String emetteur, Instant valideDu, Instant valideAu, String empreinte) {

    public CertificatVue {
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(emetteur, "emetteur");
        Objects.requireNonNull(valideDu, "valideDu");
        Objects.requireNonNull(valideAu, "valideAu");
        Objects.requireNonNull(empreinte, "empreinte");
    }
}
