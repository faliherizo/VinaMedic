package ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Objects;

/**
 * VinaSign, plateforme de signature de Vina IT Solution (VM-13e, ADR 0062) : serveur (API v1), émetteur des jetons (audience de
 * l'assertion ; le serveur par défaut), applications des tenants au coffre — JSON {@code {"<tenant>": {"clientId": "…", "kid": "…",
 * "clePrivee": "<PKCS#8 Base64>"}}} —, ancres de confiance des cachets (certificats PEM) et délai des appels. Applications vides :
 * aucun tenant ne signe par VinaSign ; les ancres restent lues pour vérifier les notes déjà scellées.
 */
@ConfigurationProperties("vinamedic.notes.vinasign")
public record ProprietesVinaSign(String serveur, String emetteur, String applications, String ancres, Duration delai) {

    private static final Duration DELAI = Duration.ofSeconds(10);

    public ProprietesVinaSign {
        serveur = Objects.requireNonNullElse(serveur, "").strip();
        emetteur = Objects.requireNonNullElse(emetteur, "").strip();
        applications = Objects.requireNonNullElse(applications, "");
        ancres = Objects.requireNonNullElse(ancres, "");
        delai = Objects.requireNonNullElse(delai, DELAI);
    }

    @Override
    public String toString() {
        return "ProprietesVinaSign[serveur=" + serveur + ", applications=***]";
    }
}
