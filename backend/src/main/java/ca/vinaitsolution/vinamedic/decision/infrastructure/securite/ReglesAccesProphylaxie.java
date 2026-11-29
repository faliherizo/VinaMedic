package ca.vinaitsolution.vinamedic.decision.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission de l'antibioprophylaxie chirurgicale (VM-11) ; toute autre route tombe sous le refus par défaut. La
 * saisie d'un cas est distincte de sa lecture ; les types de chirurgie servent aussi à la rédaction des règles.
 */
@Component
public class ReglesAccesProphylaxie implements ReglesAcces {

    public static final String LIRE = "decision.prophylaxie.lire";
    public static final String SAISIR = "decision.prophylaxie.saisir";
    static final String CHIRURGIES = "/api/v1/decision/chirurgies";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, SAISIR);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/api/v1/decision/types-chirurgie")
                .hasAnyAuthority(LIRE, SAISIR, ReglesAccesDecision.ADMINISTRER_REGLES, ReglesAccesDecision.APPROUVER_REGLES)
                .requestMatchers(HttpMethod.GET, CHIRURGIES, CHIRURGIES + "/*", "/api/v1/decision/antibioprophylaxie/conformite")
                .hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, CHIRURGIES, CHIRURGIES + "/*/annulation").hasAuthority(SAISIR);
    }
}
