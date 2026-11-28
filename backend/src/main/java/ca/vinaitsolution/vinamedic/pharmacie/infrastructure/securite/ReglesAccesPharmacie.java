package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module pharmacie (VM-01, VM-04) ; toute autre route du module tombe sous le refus par défaut. */
@Component
public class ReglesAccesPharmacie implements ReglesAcces {

    public static final String LIRE = "pharmacie.lire";
    public static final String ADMINISTRER = "pharmacie.administrer";
    /** Lecture des antibiotiques administrés à un usager (VM-04) : donnée clinique, distincte de la lecture du référentiel. */
    public static final String LIRE_ADMINISTRATIONS = "pharmacie.administration.lire";
    static final String ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
    static final String PARAMETRES = "/api/v1/pharmacie/parametres";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ADMINISTRER, LIRE_ADMINISTRATIONS);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, ANTIMICROBIENS, ANTIMICROBIENS + "/*", PARAMETRES).hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, "/api/v1/patients/*/administrations").hasAuthority(LIRE_ADMINISTRATIONS)
                .requestMatchers(HttpMethod.POST, ANTIMICROBIENS, ANTIMICROBIENS + "/*/ddd", ANTIMICROBIENS + "/*/surveillance",
                        ANTIMICROBIENS + "/*/surveillance/retrait").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.PUT, ANTIMICROBIENS + "/*", PARAMETRES).hasAuthority(ADMINISTRER);
    }
}
