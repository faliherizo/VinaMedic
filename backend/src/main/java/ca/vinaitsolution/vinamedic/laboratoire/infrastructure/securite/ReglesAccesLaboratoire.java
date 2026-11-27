package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module laboratoire (ST-01 bis). */
@Component
public class ReglesAccesLaboratoire implements ReglesAcces {

    public static final String LIRE = "laboratoire.lire";
    public static final String ADMINISTRER = "laboratoire.administrer";
    static final String PARAMETRES = "/api/v1/laboratoire/parametres";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ADMINISTRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, PARAMETRES, "/api/v1/patients/*/resultats").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, PARAMETRES).hasAuthority(ADMINISTRER);
    }
}
