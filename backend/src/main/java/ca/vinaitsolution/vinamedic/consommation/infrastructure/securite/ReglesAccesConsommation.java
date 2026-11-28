package ca.vinaitsolution.vinamedic.consommation.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Matrice route × permission du module consommation (VM-07) ; toute autre route tombe sous le refus par défaut. La lecture des
 * antibiotiques d'un usager (renseignement de santé) est distincte des indicateurs de population, et le paramétrage de la lecture.
 */
@Component
public class ReglesAccesConsommation implements ReglesAcces {

    public static final String LIRE = "consommation.lire";
    public static final String LIRE_USAGER = "consommation.usager.lire";
    public static final String PARAMETRER = "consommation.parametrer";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, LIRE_USAGER, PARAMETRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, "/api/v1/consommation/indicateurs", "/api/v1/consommation/dimensions",
                        "/api/v1/consommation/conversions").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, "/api/v1/consommation/conversions").hasAuthority(PARAMETRER)
                .requestMatchers(HttpMethod.GET, "/api/v1/patients/*/antibiotiques-infection").hasAuthority(LIRE_USAGER);
    }
}
