package ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Objects;

/**
 * Certificats des établissements (VM-13d, ADR 0061), fournis par le coffre : JSON {@code {"<tenant>": {"pkcs12": "<Base64>",
 * "motDePasse": "…", "retires": ["<certificat DER en Base64>", …]}}}. Jamais en base ni en journal ; vide : aucun tenant ne signe par
 * un certificat.
 */
@ConfigurationProperties("vinamedic.notes")
public record ProprietesCertificatsNotes(String certificats) {

    public ProprietesCertificatsNotes {
        certificats = Objects.requireNonNullElse(certificats, "");
    }

    @Override
    public String toString() {
        return "ProprietesCertificatsNotes[***]";
    }
}
