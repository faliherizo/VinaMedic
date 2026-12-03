package ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesVinaSign;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Applications VinaSign des tenants et ancres de confiance (VM-13e, ADR 0062), lues une fois au démarrage depuis le coffre. Un coffre
 * illisible, une clé ni RSA ni EC P-256, un serveur absent ou non HTTPS (hors développement) ou des applications sans ancre arrêtent
 * le démarrage : jamais une signature silencieusement dégradée.
 */
public final class RegistreVinaSign {

    private static final int BITS_P256 = 256;

    private final Optional<URI> serveur;
    private final String emetteur;
    private final Map<LocataireId, Application> applications;
    private final List<X509Certificate> ancres;

    /** Application cliente d'un tenant chez VinaSign : identifiant client, identifiant de clé et clé privée (jamais montrée). */
    public record Application(String clientId, String kid, PrivateKey cle) {

        public Application {
            boolean estRsa = cle instanceof RSAPrivateKey;
            boolean estP256 = cle instanceof ECPrivateKey ec && ec.getParams().getCurve().getField().getFieldSize() == BITS_P256;
            if (clientId.isBlank() || !(estRsa || estP256)) {
                throw new IllegalStateException("Application VinaSign illisible : clientId et clé RSA ou EC P-256 exigés");
            }
        }

        @Override
        public String toString() {
            return "Application[" + clientId + "]";
        }
    }

    private RegistreVinaSign(Optional<URI> serveur, String emetteur, Map<LocataireId, Application> applications,
                             List<X509Certificate> ancres) {
        this.serveur = serveur;
        this.emetteur = emetteur;
        this.applications = Map.copyOf(applications);
        this.ancres = List.copyOf(ancres);
    }

    /** Registre décrit par le coffre ; {@code exigerHttps} hors développement local et essais. */
    public static RegistreVinaSign lire(ProprietesVinaSign proprietes, boolean exigerHttps) {
        Map<LocataireId, Application> applications = applications(proprietes.applications());
        List<X509Certificate> ancres = ancres(proprietes.ancres());
        Optional<URI> serveur = Optional.of(proprietes.serveur()).filter(texte -> !texte.isBlank()).map(URI::create);
        if (!applications.isEmpty()) {
            exigerServeur(serveur, exigerHttps);
            exigerAncres(ancres);
        }
        String emetteur = proprietes.emetteur().isBlank() ? serveur.map(URI::toString).orElse("") : proprietes.emetteur();
        return new RegistreVinaSign(serveur, emetteur, applications, ancres);
    }

    public Optional<Application> application(LocataireId locataire) {
        return Optional.ofNullable(applications.get(locataire));
    }

    /** Adresse d'une route de VinaSign ; un tenant n'a d'application que si le serveur est déclaré. */
    public URI point(String chemin) {
        return serveur.orElseThrow(() -> new IllegalStateException("Serveur VinaSign non déclaré")).resolve(chemin);
    }

    public String serveur() {
        return serveur.map(URI::toString).orElse("");
    }

    public String emetteur() {
        return emetteur;
    }

    public List<X509Certificate> ancres() {
        return ancres;
    }

    private static void exigerServeur(Optional<URI> serveur, boolean exigerHttps) {
        boolean estAbsolu = serveur.filter(URI::isAbsolute).isPresent();
        boolean estHttps = serveur.map(URI::getScheme).filter("https"::equals).isPresent();
        if (!estAbsolu || exigerHttps && !estHttps) {
            throw new IllegalStateException("Serveur VinaSign absent ou non HTTPS : VINAMEDIC_NOTES_VINASIGN_SERVEUR");
        }
    }

    private static void exigerAncres(List<X509Certificate> ancres) {
        if (ancres.isEmpty()) {
            throw new IllegalStateException("Aucune ancre de confiance VinaSign : VINAMEDIC_NOTES_VINASIGN_ANCRES");
        }
    }

    private static Map<LocataireId, Application> applications(String json) {
        Map<LocataireId, Application> applications = new HashMap<>();
        if (json.isBlank()) {
            return applications;
        }
        try {
            JsonNode racine = JsonMapper.builder().build().readTree(json);
            racine.properties().forEach(entree -> applications.put(new LocataireId(UUID.fromString(entree.getKey())),
                    new Application(entree.getValue().path("clientId").asString(""), entree.getValue().path("kid").asString(""),
                            cle(entree.getValue().path("clePrivee").asString("")))));
        } catch (RuntimeException illisible) {
            throw new IllegalStateException("Applications VinaSign illisibles : VINAMEDIC_NOTES_VINASIGN_APPLICATIONS", illisible);
        }
        return applications;
    }

    /** Clé PKCS#8 essayée en RSA puis en courbe elliptique. */
    private static PrivateKey cle(String base64) {
        PKCS8EncodedKeySpec specification = new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64.strip()));
        return Stream.of("RSA", "EC").map(algorithme -> generer(algorithme, specification)).flatMap(Optional::stream).findFirst()
                .orElseThrow(() -> new IllegalStateException("Clé VinaSign illisible (PKCS#8 RSA ou EC attendue)"));
    }

    private static Optional<PrivateKey> generer(String algorithme, PKCS8EncodedKeySpec specification) {
        try {
            return Optional.of(KeyFactory.getInstance(algorithme).generatePrivate(specification));
        } catch (GeneralSecurityException autreAlgorithme) {
            return Optional.empty();
        }
    }

    private static List<X509Certificate> ancres(String pem) {
        if (pem.isBlank()) {
            return List.of();
        }
        try {
            return CertificateFactory.getInstance("X.509").generateCertificates(new ByteArrayInputStream(pem.getBytes(
                    StandardCharsets.US_ASCII))).stream().map(X509Certificate.class::cast).toList();
        } catch (GeneralSecurityException illisible) {
            throw new IllegalStateException("Ancres VinaSign illisibles (certificats PEM attendus)", illisible);
        }
    }
}
