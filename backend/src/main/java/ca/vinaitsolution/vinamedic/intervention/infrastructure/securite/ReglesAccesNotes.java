package ca.vinaitsolution.vinamedic.intervention.infrastructure.securite;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.ReglesAcces;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Routes des notes évolutives (VM-13, ADR 0054) : la lecture suit {@code intervention.lire} ; rédiger, signer, imprimer et
 * administrer les modèles sont des permissions distinctes (une impression divulgue le NAM et le dossier).
 */
@Component
public class ReglesAccesNotes implements ReglesAcces {

    public static final String REDIGER = "intervention.note.rediger";
    public static final String SIGNER = "intervention.note.signer";
    public static final String IMPRIMER = "intervention.note.imprimer";
    public static final String ADMINISTRER = "intervention.modele.administrer";
    static final String MODELES = "/api/v1/intervention/modeles-notes";
    static final String NOTES = "/api/v1/intervention/notes";
    static final String PARAMETRES = "/api/v1/intervention/parametres-notes";
    static final String TYPES_DOCUMENTS = "/api/v1/intervention/types-documents";
    static final String NOTES_INTERVENTION = "/api/v1/intervention/interventions/*/notes";

    @Override
    public Set<String> permissions() {
        return Set.of(REDIGER, SIGNER, IMPRIMER, ADMINISTRER);
    }

    @Override
    public void appliquer(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry autorisations) {
        autorisations.requestMatchers(HttpMethod.GET, MODELES, TYPES_DOCUMENTS).hasAnyAuthority(ReglesAccesIntervention.LIRE, ADMINISTRER)
                .requestMatchers(HttpMethod.POST, MODELES).hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.PUT, MODELES + "/*").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, PARAMETRES).hasAnyAuthority(ADMINISTRER, ReglesAccesDepots.ADMINISTRER)
                .requestMatchers(HttpMethod.PUT, PARAMETRES, PARAMETRES + "/signature").hasAuthority(ADMINISTRER)
                .requestMatchers(HttpMethod.GET, NOTES_INTERVENTION, NOTES + "/*", NOTES + "/*/verification")
                .hasAuthority(ReglesAccesIntervention.LIRE)
                .requestMatchers(HttpMethod.POST, NOTES_INTERVENTION).hasAuthority(REDIGER)
                .requestMatchers(HttpMethod.PUT, NOTES + "/*").hasAuthority(REDIGER)
                .requestMatchers(HttpMethod.POST, NOTES + "/*/signature").hasAuthority(SIGNER)
                .requestMatchers(HttpMethod.GET, NOTES + "/*/pdf").hasAuthority(IMPRIMER);
    }
}
