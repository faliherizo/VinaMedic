package ca.vinaitsolution.vinamedic.intervention.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module intervention (VM-12 ; matrice des opérations : {@code intervention.creer} /
 * {@code .modifier}) ; toute autre route du module tombe sous le refus par défaut. Lire, consigner et suivre ou corriger sont
 * trois permissions distinctes.
 */
@Component
public class ReglesAccesIntervention implements ReglesAcces {

    public static final String LIRE = "intervention.lire";
    public static final String CREER = "intervention.creer";
    public static final String MODIFIER = "intervention.modifier";
    static final String INTERVENTIONS = "/api/v1/intervention/interventions";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, CREER, MODIFIER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, INTERVENTIONS, INTERVENTIONS + "/options", INTERVENTIONS + "/*").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, "/api/v1/intervention/catalogues").hasAnyAuthority(LIRE, CREER, MODIFIER)
                .requestMatchers(HttpMethod.POST, INTERVENTIONS).hasAuthority(CREER)
                .requestMatchers(HttpMethod.POST, INTERVENTIONS + "/*/suivis", INTERVENTIONS + "/*/corrections").hasAuthority(MODIFIER);
    }
}
