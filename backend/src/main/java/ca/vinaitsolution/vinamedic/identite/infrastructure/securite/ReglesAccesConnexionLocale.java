package ca.vinaitsolution.vinamedic.identite.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

/**
 * Connexion par compte local (VM-02, ADR 0039) : quatre routes publiques, déclarées une à une — on s'y connecte, on y demande un lien,
 * on y définit son mot de passe par le jeton du lien (qui fait foi), on y lit la longueur minimale à annoncer. Dans tous les profils :
 * c'est un mode de connexion de production, activé par tenant (donnée), non une commodité de développement.
 */
@Component
public class ReglesAccesConnexionLocale implements ReglesAcces {

    public static final String RACINE = "/api/v1/connexion/locale";

    @Override
    public void appliquer(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.POST, RACINE + "/sessions", RACINE + "/reinitialisations", RACINE + "/mot-de-passe")
                .permitAll()
                .requestMatchers(HttpMethod.GET, RACINE + "/politique").permitAll();
    }
}
