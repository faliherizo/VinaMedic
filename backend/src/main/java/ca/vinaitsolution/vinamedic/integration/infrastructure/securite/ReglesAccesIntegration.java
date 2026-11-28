package ca.vinaitsolution.vinamedic.integration.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module integration (ST-01). La réception est une permission distincte, à attribuer au seul
 * compte de service du moteur d'interface : il dépose des messages mais ne lit ni ne configure rien.
 */
@Component
public class ReglesAccesIntegration implements ReglesAcces {

    public static final String LIRE = "integration.lire";
    public static final String ADMINISTRER = "integration.administrer";
    public static final String RECEVOIR = "integration.recevoir";
    public static final String MIGRER = "integration.migrer";
    static final String CHEMIN = "/api/v1/integration";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, ADMINISTRER, RECEVOIR, MIGRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, CHEMIN + "/connecteurs", CHEMIN + "/exceptions", CHEMIN + "/ecouteurs").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, CHEMIN + "/connecteurs", CHEMIN + "/connecteurs/*/desactivation",
                        CHEMIN + "/connecteurs/*/reactivation", CHEMIN + "/exceptions/*/rejeu").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.POST, CHEMIN + "/connecteurs/*/messages").hasAuthority(RECEVOIR)
                .requestMatchers(HttpMethod.POST, CHEMIN + "/connecteurs/*/lots").hasAuthority(MIGRER)
                .requestMatchers(HttpMethod.GET, CHEMIN + "/lots").hasAuthority(MIGRER);
    }
}
