package ca.vinaitsolution.vinamedic.patient.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/** Matrice route × permission du module patient (ADR 0007) ; le démasquage est une permission distincte (EF-026). */
@Component
public class ReglesAccesPatient implements ReglesAcces {

    public static final String LIRE = "patient.lire";
    public static final String CREER = "patient.creer";
    public static final String DEMASQUER = "patient.identifiant.demasquer";
    static final String PATIENTS = "/api/v1/patients";

    @Override
    public Set<String> permissions() {
        return Set.of(LIRE, CREER, DEMASQUER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, PATIENTS + "/*").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, PATIENTS + "/recherches").hasAuthority(LIRE)
                .requestMatchers(HttpMethod.POST, PATIENTS).hasAuthority(CREER)
                .requestMatchers(HttpMethod.POST, PATIENTS + "/*/identifiants/*/demasquage").hasAuthority(DEMASQUER);
    }
}
