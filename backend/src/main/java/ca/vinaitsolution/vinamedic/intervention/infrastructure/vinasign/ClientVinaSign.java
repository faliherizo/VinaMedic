package ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.VinaSignIndisponible;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.VinaSignNonConfigure;
import com.nimbusds.jose.JOSEException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Signature d'une empreinte par le cachet de l'organisation chez VinaSign (VM-13e, ADR 0062 ; route {@code POST
 * /api/v1/empreintes/signature} de l'API v1, mode empreinte VS-ADR-005) : seule l'empreinte SHA-256 part ; le CMS détaché rendu est
 * vérifié avant d'être retenu (R-12). Injoignable, refus, réponse illisible, assertion impossible à signer ou CMS non conforme :
 * {@link VinaSignIndisponible} (503),
 * et le jeton du tenant est oublié.
 */
public final class ClientVinaSign {

    public static final String SIGNATURE = "/api/v1/empreintes/signature";

    private final RegistreVinaSign registre;
    private final JetonsVinaSign jetons;
    private final VerificateurCmsVinaSign verificateur;
    private final RestClient http;

    /** CMS rendu par VinaSign et cachet qui l'a signé, vérifiés. */
    public record CmsVerifie(byte[] cms, VerificateurCmsVinaSign.Cachet cachet) {
    }

    /** Corps de la demande : empreinte SHA-256 en hexadécimal. */
    record Demande(String sha256) {
    }

    /** Corps de la réponse : CMS détaché DER en Base64, horodaté ou non. */
    record Reponse(String cms, boolean horodatee) {
    }

    public ClientVinaSign(RegistreVinaSign registre, JetonsVinaSign jetons, VerificateurCmsVinaSign verificateur, RestClient http) {
        this.registre = registre;
        this.jetons = jetons;
        this.verificateur = verificateur;
        this.http = http;
    }

    public CmsVerifie signer(LocataireId locataire, byte[] sha256) {
        RegistreVinaSign.Application application = registre.application(locataire).orElseThrow(VinaSignNonConfigure::new);
        try {
            Reponse reponse = http.post().uri(registre.point(SIGNATURE)).header(HttpHeaders.AUTHORIZATION, "Bearer "
                    + jetons.jeton(locataire, application)).contentType(MediaType.APPLICATION_JSON)
                    .body(new Demande(HexFormat.of().formatHex(sha256))).retrieve().body(Reponse.class);
            byte[] cms = Optional.ofNullable(reponse).map(Reponse::cms).map(Base64.getDecoder()::decode)
                    .orElseThrow(VinaSignIndisponible::new);
            return verificateur.verifier(cms, sha256).map(cachet -> new CmsVerifie(cms, cachet)).orElseThrow(VinaSignIndisponible::new);
        } catch (RestClientException | IllegalArgumentException | VinaSignIndisponible | JOSEException panne) {
            jetons.oublier(locataire);
            throw new VinaSignIndisponible();
        }
    }
}
