package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module microbiologie (VM-05, VM-14) ; toute autre route tombe sous le refus par défaut. */
@Component
public class ReglesAccesMicrobiologie implements ReglesAcces {

    public static final String LIRE = "microbiologie.lire";
    public static final String CUMUL_LIRE = "microbiologie.cumul.lire";
    public static final String CUMUL_EXPORTER = "microbiologie.cumul.exporter";
    public static final String CUMUL_PARAMETRER = "microbiologie.cumul.parametrer";
    private static final String CUMULS = "/api/v1/microbiologie/antibiogrammes-cumules";
    private static final String PARAMETRES = "/api/v1/microbiologie/parametres-cumul";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, CUMUL_LIRE, CUMUL_EXPORTER, CUMUL_PARAMETRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/api/v1/patients/*/antibiogrammes").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.GET, CUMULS + "/export").hasAuthority(CUMUL_EXPORTER)
                .requestMatchers(HttpMethod.GET, CUMULS, CUMULS + "/options", PARAMETRES).hasAuthority(CUMUL_LIRE)
                .requestMatchers(HttpMethod.PUT, PARAMETRES).hasAuthority(CUMUL_PARAMETRER);
    }
}
