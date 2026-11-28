package ca.vinaitsolution.vinamedic.suivi.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module suivi (VM-08) ; toute autre route tombe sous le refus par défaut. */
@Component
public class ReglesAccesSuivi implements ReglesAcces {

    public static final String LIRE_LIGNE_TEMPS = "suivi.ligne-temps.lire";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE_LIGNE_TEMPS);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/api/v1/patients/*/ligne-temps").hasAuthority(LIRE_LIGNE_TEMPS);
    }
}
