package ca.vinaitsolution.vinamedic.suivi.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module suivi (VM-08, VM-09) ; toute autre route tombe sous le refus par défaut. */
@Component
public class ReglesAccesSuivi implements ReglesAcces {

    public static final String LIRE_LIGNE_TEMPS = PorteeListes.LIRE_LIGNE_TEMPS;
    public static final String GERER_LISTES = PorteeListes.GERER;
    public static final String TRANSFERER_SUIVI = PorteeListes.TRANSFERER;
    static final String LISTES = "/api/v1/listes-travail";
    static final String SUIVI = "/api/v1/patients/*/suivi";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE_LIGNE_TEMPS, GERER_LISTES, TRANSFERER_SUIVI);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/api/v1/patients/*/ligne-temps").hasAuthority(LIRE_LIGNE_TEMPS)
                .requestMatchers(HttpMethod.GET, LISTES, LISTES + "/options", LISTES + "/*", LISTES + "/*/usagers", LISTES + "/*/export",
                        LISTES + "/*/valeurs-filtres")
                .hasAuthority(GERER_LISTES)
                .requestMatchers(HttpMethod.POST, LISTES, LISTES + "/*/usagers").hasAuthority(GERER_LISTES)
                .requestMatchers(HttpMethod.PUT, LISTES + "/*", LISTES + "/*/usagers/*").hasAuthority(GERER_LISTES)
                .requestMatchers(HttpMethod.GET, SUIVI).hasAnyAuthority(GERER_LISTES, TRANSFERER_SUIVI)
                .requestMatchers(HttpMethod.POST, SUIVI).hasAuthority(TRANSFERER_SUIVI)
                .requestMatchers(HttpMethod.PUT, SUIVI).hasAuthority(TRANSFERER_SUIVI)
                .requestMatchers(HttpMethod.GET, "/api/v1/suivi/destinataires").hasAuthority(TRANSFERER_SUIVI);
    }
}
