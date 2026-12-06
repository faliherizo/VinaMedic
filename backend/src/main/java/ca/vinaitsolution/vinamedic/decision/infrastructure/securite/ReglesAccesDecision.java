package ca.vinaitsolution.vinamedic.decision.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import ca.vinaitsolution.vinamedic.decision.application.port.PermissionsPersonne;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module decision (VM-10) ; toute autre route du module tombe sous le refus par défaut. La
 * rédaction et l'approbation d'une règle sont deux permissions distinctes (quatre yeux, P6).
 */
@Component
public class ReglesAccesDecision implements ReglesAcces {

    public static final String LIRE_ALERTES = "decision.alertes.lire";
    public static final String TRAITER_ALERTES = PermissionsPersonne.TRAITER_ALERTES;
    public static final String ADMINISTRER_REGLES = "decision.regles.administrer";
    public static final String APPROUVER_REGLES = "decision.regles.approuver";
    static final String ALERTES = "/api/v1/decision/alertes";
    static final String REGLES = "/api/v1/decision/regles";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE_ALERTES, TRAITER_ALERTES, ADMINISTRER_REGLES, APPROUVER_REGLES);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, ALERTES, ALERTES + "/options", ALERTES + "/*").hasAuthority(LIRE_ALERTES)
                .requestMatchers(HttpMethod.POST, ALERTES + "/*/vue", ALERTES + "/*/report", ALERTES + "/*/impertinence")
                .hasAuthority(TRAITER_ALERTES)
                .requestMatchers(HttpMethod.GET, "/api/v1/decision/priorites")
                .hasAnyAuthority(LIRE_ALERTES, ADMINISTRER_REGLES, APPROUVER_REGLES)
                .requestMatchers(HttpMethod.GET, "/api/v1/decision/strategies", REGLES, REGLES + "/*")
                .hasAnyAuthority(ADMINISTRER_REGLES, APPROUVER_REGLES)
                .requestMatchers(HttpMethod.POST, REGLES, REGLES + "/*/versions").hasAuthority(ADMINISTRER_REGLES)
                .requestMatchers(HttpMethod.POST, REGLES + "/*/versions/*/approbation", REGLES + "/*/versions/*/refus")
                .hasAuthority(APPROUVER_REGLES);
    }
}
