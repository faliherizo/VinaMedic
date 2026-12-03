package ca.vinaitsolution.vinamedic.intervention.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Routes du dépôt des notes au dossier (VM-13c, ADR 0060) : administrer la stratégie et rejouer un échec relève de l'administration des
 * interfaces ; récupérer un document et l'accuser, du compte de service du système de l'établissement (une récupération divulgue le
 * NAM et le dossier). Les dépôts d'une note se lisent avec la note.
 */
@Component
public class ReglesAccesDepots implements ReglesAcces {

    public static final String ADMINISTRER = "intervention.depot.administrer";
    public static final String RECUPERER = "intervention.depot.recuperer";
    static final String DEPOTS = "/api/v1/intervention/depots";

    @Override
    public Set<String> permissions() {
        return Set.of(ADMINISTRER, RECUPERER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.PUT, ReglesAccesNotes.PARAMETRES + "/depot").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, DEPOTS).hasAnyAuthority(ADMINISTRER, RECUPERER)
                .requestMatchers(HttpMethod.GET, DEPOTS + "/*/document").hasAuthority(RECUPERER)
                .requestMatchers(HttpMethod.POST, DEPOTS + "/*/accuse").hasAuthority(RECUPERER)
                .requestMatchers(HttpMethod.POST, DEPOTS + "/*/rejeu").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, ReglesAccesNotes.NOTES + "/*/depots").hasAnyAuthority(ReglesAccesIntervention.LIRE, ADMINISTRER);
    }
}
