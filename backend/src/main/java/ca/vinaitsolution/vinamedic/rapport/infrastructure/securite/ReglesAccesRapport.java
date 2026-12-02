package ca.vinaitsolution.vinamedic.rapport.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Routes des rapports (VM-15) : exécuter et exporter avec {@code rapport.executer} ; administrer les modèles, permission distincte. */
@Component
public class ReglesAccesRapport implements ReglesAcces {

    public static final String EXECUTER = "rapport.executer";
    public static final String ADMINISTRER = "rapport.modeles.administrer";
    static final String RAPPORT = "/api/v1/rapport";

    @Override
    public Set<String> permissions() {
        return Set.of(EXECUTER, ADMINISTRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, RAPPORT + "/types", RAPPORT + "/modeles", RAPPORT + "/filtres/*/valeurs")
                .hasAnyAuthority(EXECUTER, ADMINISTRER)
                .requestMatchers(HttpMethod.POST, RAPPORT + "/modeles").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.PUT, RAPPORT + "/modeles/*").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, RAPPORT + "/modeles/*/execution", RAPPORT + "/modeles/*/export").hasAuthority(EXECUTER)
                .requestMatchers(HttpMethod.POST, RAPPORT + "/executions", RAPPORT + "/exports").hasAuthority(EXECUTER);
    }
}
