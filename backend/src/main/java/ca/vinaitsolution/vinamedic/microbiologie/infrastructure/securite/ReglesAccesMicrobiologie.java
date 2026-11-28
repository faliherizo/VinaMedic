package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module microbiologie (VM-05) ; toute autre route tombe sous le refus par défaut. */
@Component
public class ReglesAccesMicrobiologie implements ReglesAcces {

    public static final String LIRE = "microbiologie.lire";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/api/v1/patients/*/antibiogrammes").hasAuthority(LIRE);
    }
}
