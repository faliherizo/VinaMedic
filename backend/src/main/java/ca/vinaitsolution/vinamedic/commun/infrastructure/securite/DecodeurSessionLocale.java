package ca.vinaitsolution.vinamedic.commun.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.CleSessionLocale;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.time.Clock;

/**
 * Jeton d'une session ouverte par compte local (ADR 0039) : signature RS256 de la plateforme, émetteur, audience, expiration, sujet,
 * tenant, génération en vigueur du compte et durée absolue depuis l'authentification ({@code auth_time}). Le jeton rendu ne garde que ces revendications ; une identité externe ou une portée
 * qu'il annoncerait est refusée. Les permissions restent résolues côté serveur (ConvertisseurJeton).
 */
public class DecodeurSessionLocale implements JwtDecoder {

    private final NimbusJwtDecoder decodeur;
    private final String emetteur;

    public DecodeurSessionLocale(CleSessionLocale cle, SessionsLocales sessions) {
        this.emetteur = cle.emetteur();
        this.decodeur = NimbusJwtDecoder.withPublicKey(cle.clePublique()).signatureAlgorithm(SignatureAlgorithm.RS256).build();
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(emetteur),
                new ValidateurExpiration(), ValidateurAudience.obligatoire(cle.audience()), new ValidateurSujet(DecodeurSujet.SUB),
                new ValidateurLocataire(), new ValidateurGenerationSessionLocale(sessions),
                new ValidateurDureeAbsolue(cle.duree(), Clock.systemUTC())));
    }

    /** Émetteur des sessions locales : sert à aiguiller le jeton vers ce décodeur. */
    public String emetteur() {
        return emetteur;
    }

    @Override
    public Jwt decode(String jeton) {
        Jwt verifie = decodeur.decode(jeton);
        if (verifie.hasClaim(RevendicationsJeton.SUJET_EXTERNE) || verifie.hasClaim(RevendicationsJeton.PORTEE)
                || verifie.hasClaim(RevendicationsJeton.PERMISSIONS)) {
            throw new BadJwtException("Revendication étrangère à une session locale");
        }
        return verifie;
    }
}
