package ca.vinaitsolution.vinamedic.intervention.infrastructure.vinasign;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.crypto.ECDSAVerifier;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.DERSet;
import org.bouncycastle.asn1.cms.Attribute;
import org.bouncycastle.asn1.cms.AttributeTable;
import org.bouncycastle.asn1.ess.ESSCertIDv2;
import org.bouncycastle.asn1.ess.SigningCertificateV2;
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.asn1.pkcs.PKCSObjectIdentifiers;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.ExtendedKeyUsage;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyPurposeId;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.jcajce.JcaCertStore;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.cms.CMSAbsentContent;
import org.bouncycastle.cms.CMSSignedData;
import org.bouncycastle.cms.CMSSignedDataGenerator;
import org.bouncycastle.cms.DefaultSignedAttributeTableGenerator;
import org.bouncycastle.cms.SignerInformation;
import org.bouncycastle.cms.SignerInformationStore;
import org.bouncycastle.cms.jcajce.JcaSignerInfoGeneratorBuilder;
import org.bouncycastle.cms.jcajce.JcaSimpleSignerInfoGeneratorBuilder;
import org.bouncycastle.operator.DigestCalculator;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaDigestCalculatorProviderBuilder;
import org.bouncycastle.tsp.TimeStampRequestGenerator;
import org.bouncycastle.tsp.TimeStampTokenGenerator;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.X509Certificate;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Doublure HTTP de VinaSign (VM-13e) sur un port libre de la boucle locale, conforme au contrôleur {@code EmpreinteController} et au
 * point de jeton de VinaSign : {@code POST /oauth2/token} vérifie l'assertion {@code private_key_jwt} (signature par la clé publique de
 * l'application, émetteur, audience, portée) ; {@code POST /api/v1/empreintes/signature} exige le jeton émis et rend un CMS détaché
 * sur l'empreinte fournie, comme le cachet de VinaSign (CAdES-B : signingCertificateV2, signing-time, chaîne incluse) horodaté par
 * une autorité RFC 3161 d'essai. Les modes simulent les pannes et les réponses non conformes.
 */
public final class VinaSignEssai implements AutoCloseable {

    /** Comportement de la doublure. */
    public enum Mode {
        NORMAL, PANNE, JETON_REFUSE, SANS_JETON, SANS_CMS, CMS_ILLISIBLE, CACHET_ETRANGER, CACHET_EXPIRE, CACHET_FUTUR, AUTRE_EMPREINTE,
        AUTRE_CONDENSE, SANS_HEURE, DEUX_SIGNATAIRES
    }

    public static final String CLIENT = "vinamedic-essai";
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Duration JOUR = Duration.ofDays(1);

    private final HttpServer serveur;
    private final KeyPair application = paire();
    private final KeyPair applicationRsa = paireRsa();
    private final KeyPair autorite = paire();
    private final KeyPair cachet = paire();
    private final KeyPair horodatage = paire();
    private final X509Certificate ancre;
    private final X509Certificate certificatCachet;
    private final X509Certificate certificatExpire;
    private final X509Certificate certificatFutur;
    private final X509Certificate certificatEtranger;
    private final X509Certificate certificatHorodatage;
    private final AtomicInteger jetonsEmis = new AtomicInteger();
    private final AtomicInteger signatures = new AtomicInteger();
    private volatile Mode mode = Mode.NORMAL;

    private VinaSignEssai() throws IOException {
        Instant maintenant = Instant.now();
        String ac = "CN=AC VinaSign d'essai";
        ancre = certificat(new Gabarit(ac, ac, autorite.getPublic(), maintenant.minus(JOUR), maintenant.plus(JOUR.multipliedBy(365)),
                Usage.AUTORITE), autorite.getPrivate());
        certificatCachet = certificat(new Gabarit("CN=Cachet VinaSign CISSS d'essai", ac, cachet.getPublic(), maintenant.minus(JOUR),
                maintenant.plus(JOUR.multipliedBy(30)), Usage.CACHET), autorite.getPrivate());
        certificatExpire = certificat(new Gabarit("CN=Cachet VinaSign expire", ac, cachet.getPublic(),
                maintenant.minus(JOUR.multipliedBy(10)), maintenant.minus(JOUR.multipliedBy(2)), Usage.CACHET), autorite.getPrivate());
        certificatFutur = certificat(new Gabarit("CN=Cachet VinaSign futur", ac, cachet.getPublic(),
                maintenant.plus(JOUR.multipliedBy(2)), maintenant.plus(JOUR.multipliedBy(30)), Usage.CACHET), autorite.getPrivate());
        certificatEtranger = certificat(new Gabarit("CN=Cachet etranger", "CN=Cachet etranger", cachet.getPublic(),
                maintenant.minus(JOUR), maintenant.plus(JOUR), Usage.CACHET), cachet.getPrivate());
        certificatHorodatage = certificat(new Gabarit("CN=Horodatage d'essai", ac, horodatage.getPublic(), maintenant.minus(JOUR),
                maintenant.plus(JOUR.multipliedBy(30)), Usage.HORODATAGE), autorite.getPrivate());
        serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveur.createContext("/oauth2/token", this::jeton);
        serveur.createContext("/api/v1/empreintes/signature", this::signer);
        serveur.start();
    }

    public static VinaSignEssai demarrer() {
        try {
            return new VinaSignEssai();
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public String serveur() {
        return "http://127.0.0.1:" + serveur.getAddress().getPort();
    }

    /** JSON du coffre : une application par tenant, même client et même clé EC P-256 en PKCS#8. */
    public String applications(UUID... tenants) {
        String application = "{\"clientId\": \"" + CLIENT + "\", \"kid\": \"cle-1\", \"clePrivee\": \""
                + Base64.getEncoder().encodeToString(this.application.getPrivate().getEncoded()) + "\"}";
        return Arrays.stream(tenants).map(tenant -> "\"" + tenant + "\": " + application).collect(Collectors.joining(", ", "{", "}"));
    }

    /** JSON du coffre : l'application de ce tenant avec une clé RSA, sans identifiant de clé. */
    public String applicationRsa(UUID tenant) {
        return "{\"" + tenant + "\": {\"clientId\": \"" + CLIENT + "\", \"clePrivee\": \""
                + Base64.getEncoder().encodeToString(applicationRsa.getPrivate().getEncoded()) + "\"}}";
    }

    /** Ancre de confiance (AC des cachets), en PEM. */
    public String ancres() {
        return pem(ancre);
    }

    public X509Certificate cachet() {
        return certificatCachet;
    }

    public void mode(Mode nouveau) {
        mode = nouveau;
    }

    public int jetonsEmis() {
        return jetonsEmis.get();
    }

    public int signatures() {
        return signatures.get();
    }

    /** CMS d'empreinte tel que VinaSign le rend, sur ce SHA-256, par le cachet de l'AC d'essai. */
    public byte[] cms(byte[] sha256) {
        return cms(sha256, cachet.getPrivate(), certificatCachet, Instant.now());
    }

    @Override
    public void close() {
        serveur.stop(0);
    }

    private void jeton(HttpExchange echange) throws IOException {
        Map<String, String> formulaire = formulaire(new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        boolean estValide = assertionValide(formulaire.getOrDefault("client_assertion", ""))
                && "client_credentials".equals(formulaire.get("grant_type")) && CLIENT.equals(formulaire.get("client_id"))
                && "empreintes-signer".equals(formulaire.get("scope"))
                && JetonsVinaSign.TYPE_ASSERTION.equals(formulaire.get("client_assertion_type"));
        if (!estValide || mode == Mode.JETON_REFUSE) {
            repondre(echange, 401, "{\"type\": \"about:blank\", \"status\": 401}");
            return;
        }
        String corps = mode == Mode.SANS_JETON ? "{\"token_type\": \"Bearer\"}"
                : "{\"access_token\": \"jeton-" + jetonsEmis.incrementAndGet() + "\", \"token_type\": \"Bearer\", \"expires_in\": 300}";
        repondre(echange, 200, corps);
    }

    private boolean assertionValide(String assertion) {
        try {
            SignedJWT jeton = SignedJWT.parse(assertion);
            boolean estRsa = JWSAlgorithm.RS256.equals(jeton.getHeader().getAlgorithm());
            boolean estSignee = estRsa ? jeton.verify(new RSASSAVerifier((RSAPublicKey) applicationRsa.getPublic()))
                    : jeton.verify(new ECDSAVerifier((ECPublicKey) application.getPublic()));
            String kidAttendu = estRsa ? null : "cle-1";
            return estSignee && java.util.Objects.equals(kidAttendu, jeton.getHeader().getKeyID())
                    && CLIENT.equals(jeton.getJWTClaimsSet().getIssuer()) && CLIENT.equals(jeton.getJWTClaimsSet().getSubject())
                    && jeton.getJWTClaimsSet().getAudience().contains(serveur())
                    && jeton.getJWTClaimsSet().getExpirationTime().after(new Date());
        } catch (Exception illisible) {
            return false;
        }
    }

    private void signer(HttpExchange echange) throws IOException {
        String autorisation = echange.getRequestHeaders().getFirst("Authorization");
        if (autorisation == null || !autorisation.startsWith("Bearer jeton-")) {
            repondre(echange, 401, "{\"status\": 401}");
            return;
        }
        if (mode == Mode.PANNE) {
            repondre(echange, 500, "{\"status\": 500}");
            return;
        }
        JsonNode demande = JSON.readTree(echange.getRequestBody().readAllBytes());
        byte[] sha256 = HexFormat.of().parseHex(demande.path("sha256").asString());
        signatures.incrementAndGet();
        String cms = mode == Mode.CMS_ILLISIBLE ? "pas du base64 !" : Base64.getEncoder().encodeToString(cmsDuMode(sha256));
        repondre(echange, 200, mode == Mode.SANS_CMS ? "{\"horodatee\": false}" : "{\"cms\": \"" + cms + "\", \"horodatee\": true}");
    }

    private byte[] cmsDuMode(byte[] sha256) {
        return switch (mode) {
            case CACHET_ETRANGER -> cms(sha256, cachet.getPrivate(), certificatEtranger, Instant.now());
            case CACHET_EXPIRE -> cms(sha256, cachet.getPrivate(), certificatExpire, Instant.now());
            case CACHET_FUTUR -> cms(sha256, cachet.getPrivate(), certificatFutur, Instant.now());
            case AUTRE_EMPREINTE -> cms(autre(sha256), cachet.getPrivate(), certificatCachet, Instant.now());
            case AUTRE_CONDENSE, SANS_HEURE, DEUX_SIGNATAIRES -> cmsParticulier(sha256);
            default -> cms(sha256);
        };
    }

    /** CMS non conformes : condensé SHA-384, sans heure de signature, ou deux signataires. */
    private byte[] cmsParticulier(byte[] sha256) {
        try {
            boolean estSha384 = mode == Mode.AUTRE_CONDENSE;
            AlgorithmIdentifier condense = new AlgorithmIdentifier(estSha384 ? NISTObjectIdentifiers.id_sha384 : NISTObjectIdentifiers.id_sha256);
            CMSSignedDataGenerator generateur = new CMSSignedDataGenerator();
            var signataire = new JcaSignerInfoGeneratorBuilder(algorithme -> new EmpreinteFournie(sha256, condense));
            if (mode == Mode.SANS_HEURE) {
                signataire.setSignedAttributeGenerator(parametres -> new DefaultSignedAttributeTableGenerator().getAttributes(parametres)
                        .remove(org.bouncycastle.asn1.cms.CMSAttributes.signingTime));
            }
            String algorithme = estSha384 ? "SHA384withECDSA" : "SHA256withECDSA";
            generateur.addSignerInfoGenerator(signataire.build(new JcaContentSignerBuilder(algorithme).build(cachet.getPrivate()),
                    certificatCachet));
            if (mode == Mode.DEUX_SIGNATAIRES) {
                generateur.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(autre -> new EmpreinteFournie(sha256, condense))
                        .build(new JcaContentSignerBuilder(algorithme).build(cachet.getPrivate()), certificatCachet));
            }
            generateur.addCertificates(new JcaCertStore(List.of(certificatCachet, ancre)));
            return generateur.generate(new CMSAbsentContent(), false).getEncoded();
        } catch (Exception impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** CMS détaché sur une empreinte fournie (le contenu ne transite pas), comme {@code CachetPades.signerEmpreinte}, puis horodaté. */
    private byte[] cms(byte[] sha256, PrivateKey cle, X509Certificate certificat, Instant heure) {
        try {
            AttributeTable attributs = new AttributeTable(new Attribute(PKCSObjectIdentifiers.id_aa_signingCertificateV2, new DERSet(
                    new SigningCertificateV2(new ESSCertIDv2(MessageDigest.getInstance("SHA-256").digest(certificat.getEncoded()))))));
            CMSSignedDataGenerator generateur = new CMSSignedDataGenerator();
            generateur.addSignerInfoGenerator(new JcaSignerInfoGeneratorBuilder(algorithme -> new EmpreinteFournie(sha256,
                    new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256)))
                    .setSignedAttributeGenerator(new DefaultSignedAttributeTableGenerator(attributs))
                    .build(new JcaContentSignerBuilder("SHA256withECDSA").build(cle), certificat));
            generateur.addCertificates(new JcaCertStore(List.of(certificat, ancre)));
            return horodater(generateur.generate(new CMSAbsentContent(), false), heure).getEncoded();
        } catch (Exception impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Jeton RFC 3161 sur la valeur de signature, en attribut non signé signature-time-stamp. */
    private CMSSignedData horodater(CMSSignedData signe, Instant heure) throws Exception {
        SignerInformation signataire = signe.getSignerInfos().getSigners().iterator().next();
        TimeStampTokenGenerator autoriteHorodatage = new TimeStampTokenGenerator(new JcaSimpleSignerInfoGeneratorBuilder()
                .build("SHA256withECDSA", horodatage.getPrivate(), certificatHorodatage), new JcaDigestCalculatorProviderBuilder().build()
                .get(new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256)), new ASN1ObjectIdentifier("1.3.6.1.4.1.99999.1"));
        byte[] condense = MessageDigest.getInstance("SHA-256").digest(signataire.getSignature());
        var jeton = autoriteHorodatage.generate(new TimeStampRequestGenerator().generate(NISTObjectIdentifiers.id_sha256, condense),
                BigInteger.valueOf(signatures.get()), Date.from(heure));
        Hashtable<ASN1ObjectIdentifier, Attribute> nonSignes = new Hashtable<>();
        nonSignes.put(PKCSObjectIdentifiers.id_aa_signatureTimeStampToken, new Attribute(
                PKCSObjectIdentifiers.id_aa_signatureTimeStampToken, new DERSet(jeton.toCMSSignedData().toASN1Structure())));
        return CMSSignedData.replaceSigners(signe, new SignerInformationStore(SignerInformation.replaceUnsignedAttributes(signataire,
                new AttributeTable(nonSignes))));
    }

    private static byte[] autre(byte[] sha256) {
        byte[] autre = Arrays.copyOf(sha256, sha256.length);
        autre[0] ^= 1;
        return autre;
    }

    private static Map<String, String> formulaire(String corps) {
        return Arrays.stream(corps.split("&")).map(paire -> paire.split("=", 2)).filter(paire -> paire.length == 2)
                .collect(Collectors.toMap(paire -> URLDecoder.decode(paire[0], StandardCharsets.UTF_8),
                        paire -> URLDecoder.decode(paire[1], StandardCharsets.UTF_8)));
    }

    private static void repondre(HttpExchange echange, int statut, String corps) throws IOException {
        byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
        echange.getResponseHeaders().add("Content-Type", "application/json");
        echange.sendResponseHeaders(statut, octets.length);
        try (OutputStream sortie = echange.getResponseBody()) {
            sortie.write(octets);
        }
    }

    private static KeyPair paireRsa() {
        try {
            KeyPairGenerator generateur = KeyPairGenerator.getInstance("RSA");
            generateur.initialize(2048);
            return generateur.generateKeyPair();
        } catch (Exception impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private static KeyPair paire() {
        try {
            KeyPairGenerator generateur = KeyPairGenerator.getInstance("EC");
            generateur.initialize(256);
            return generateur.generateKeyPair();
        } catch (Exception impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Rôle d'un certificat d'essai. */
    private enum Usage { AUTORITE, CACHET, HORODATAGE }

    /** Sujet, émetteur, clé publique, période et rôle d'un certificat d'essai. */
    private record Gabarit(String sujet, String emetteur, PublicKey publique, Instant debut, Instant fin, Usage usage) {
    }

    private static X509Certificate certificat(Gabarit gabarit, PrivateKey cleEmetteur) {
        try {
            JcaX509v3CertificateBuilder constructeur = new JcaX509v3CertificateBuilder(new X500Name(gabarit.emetteur()),
                    BigInteger.valueOf(System.nanoTime()), Date.from(gabarit.debut()), Date.from(gabarit.fin()),
                    new X500Name(gabarit.sujet()), gabarit.publique());
            constructeur.addExtension(Extension.basicConstraints, true, new BasicConstraints(gabarit.usage() == Usage.AUTORITE));
            if (gabarit.usage() == Usage.HORODATAGE) {
                constructeur.addExtension(Extension.extendedKeyUsage, true, new ExtendedKeyUsage(KeyPurposeId.id_kp_timeStamping));
            }
            X509CertificateHolder titulaire = constructeur.build(new JcaContentSignerBuilder("SHA256withECDSA").build(cleEmetteur));
            return new JcaX509CertificateConverter().getCertificate(titulaire);
        } catch (Exception impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public static String pem(X509Certificate certificat) {
        try {
            return "-----BEGIN CERTIFICATE-----\n" + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                    .encodeToString(certificat.getEncoded()) + "\n-----END CERTIFICATE-----\n";
        } catch (Exception impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** Calculateur qui rend l'empreinte reçue : VinaSign signe le condensé fourni, sans le contenu. */
    private record EmpreinteFournie(byte[] sha256, AlgorithmIdentifier algorithme) implements DigestCalculator {

        @Override
        public AlgorithmIdentifier getAlgorithmIdentifier() {
            return algorithme;
        }

        @Override
        public OutputStream getOutputStream() {
            return new ByteArrayOutputStream();
        }

        @Override
        public byte[] getDigest() {
            return sha256.clone();
        }
    }
}
