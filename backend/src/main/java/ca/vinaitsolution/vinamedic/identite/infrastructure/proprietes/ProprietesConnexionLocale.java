package ca.vinaitsolution.vinamedic.identite.infrastructure.proprietes;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Objects;

/** Connexion locale (VM-02) : adresse publique du client Web, base du lien de réinitialisation envoyé par courriel. */
@ConfigurationProperties("vinamedic.connexion-locale")
public record ProprietesConnexionLocale(String adresseApplication) {

    public ProprietesConnexionLocale {
        adresseApplication = Objects.requireNonNullElse(adresseApplication, "").replaceAll("/+$", "");
    }
}
