package ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.VinaSignIndisponible;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.security.interfaces.ECPrivateKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Jeton d'accès de l'application VinaSign d'un tenant (VM-13e, ADR 0062) : OAuth 2.0 <i>client credentials</i> authentifié par une
 * assertion {@code private_key_jwt} (RFC 7523 ; RS256 ou ES256 selon la clé, une minute de validité, identifiant unique), portée
 * {@code empreintes-signer} ; gardé par tenant jusqu'à 30 secondes de son échéance. La clé ne quitte jamais VinaMedic.
 */
public final class JetonsVinaSign {

    public static final String JETON = "/oauth2/token";
    public static final String PORTEE = "empreintes-signer";
    static final String TYPE_ASSERTION = "urn:ietf:params:oauth:client-assertion-type:jwt-bearer";
    private static final Duration MARGE = Duration.ofSeconds(30);
    private static final Duration VALIDITE_ASSERTION = Duration.ofMinutes(1);
    private static final long DUREE_PAR_DEFAUT = 60;

    private final RegistreVinaSign registre;
    private final RestClient http;
    private final Horloge horloge;
    private final GenerateurIdentifiant identifiants;
    private final Map<LocataireId, Jeton> jetons = new ConcurrentHashMap<>();

    private record Jeton(String valeur, Instant echeance) {
    }

    public JetonsVinaSign(RegistreVinaSign registre, RestClient http, Horloge horloge, GenerateurIdentifiant identifiants) {
        this.registre = registre;
        this.http = http;
        this.horloge = horloge;
        this.identifiants = identifiants;
    }

    /** Jeton du tenant, demandé seulement s'il manque ou approche de son échéance ; une assertion impossible à signer remonte. */
    public String jeton(LocataireId locataire, RegistreVinaSign.Application application) throws JOSEException {
        Instant maintenant = horloge.maintenant();
        Optional<Jeton> garde = Optional.ofNullable(jetons.get(locataire)).filter(jeton -> maintenant.isBefore(jeton.echeance()
                .minus(MARGE)));
        return garde.isPresent() ? garde.get().valeur() : demander(locataire, application, maintenant).valeur();
    }

    /** Jeton refusé par VinaSign (révoqué, clé renouvelée) : le prochain appel en redemande un. */
    public void oublier(LocataireId locataire) {
        jetons.remove(locataire);
    }

    private Jeton demander(LocataireId locataire, RegistreVinaSign.Application application, Instant maintenant) throws JOSEException {
        MultiValueMap<String, String> formulaire = new LinkedMultiValueMap<>();
        formulaire.add("grant_type", "client_credentials");
        formulaire.add("client_id", application.clientId());
        formulaire.add("scope", PORTEE);
        formulaire.add("client_assertion_type", TYPE_ASSERTION);
        formulaire.add("client_assertion", assertion(application, maintenant));
        JsonNode reponse = http.post().uri(registre.point(JETON)).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(formulaire)
                .retrieve().body(JsonNode.class);
        String valeur = Optional.ofNullable(reponse).map(corps -> corps.path("access_token").asString("")).filter(texte -> !texte.isBlank())
                .orElseThrow(VinaSignIndisponible::new);
        Jeton jeton = new Jeton(valeur, maintenant.plusSeconds(reponse.path("expires_in").asLong(DUREE_PAR_DEFAUT)));
        jetons.put(locataire, jeton);
        return jeton;
    }

    private String assertion(RegistreVinaSign.Application application, Instant maintenant) throws JOSEException {
        boolean estEc = application.cle() instanceof ECPrivateKey;
        JWTClaimsSet revendications = new JWTClaimsSet.Builder().issuer(application.clientId()).subject(application.clientId())
                .audience(registre.emetteur()).jwtID(identifiants.nouveau().toString()).issueTime(Date.from(maintenant))
                .expirationTime(Date.from(maintenant.plus(VALIDITE_ASSERTION))).build();
        JWSHeader entete = new JWSHeader.Builder(estEc ? JWSAlgorithm.ES256 : JWSAlgorithm.RS256).type(JOSEObjectType.JWT)
                .keyID(application.kid().isBlank() ? null : application.kid()).build();
        JWSSigner signataire = estEc ? new ECDSASigner((ECPrivateKey) application.cle()) : new RSASSASigner(application.cle());
        SignedJWT jeton = new SignedJWT(entete, revendications);
        jeton.sign(signataire);
        return jeton.serialize();
    }
}
