package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Certificats des établissements (VM-13d, ADR 0061), lus une fois au démarrage depuis le coffre : par tenant, la clé et le certificat
 * courants (PKCS#12) et les certificats retirés (sans clé), gardés pour vérifier les notes anciennes. Un magasin illisible arrête le
 * démarrage (jamais une signature silencieusement dégradée). L'identifiant d'un certificat est le début de son empreinte SHA-256.
 */
public final class MagasinCertificats {

    private static final int CARACTERES_IDENTIFIANT = 32;

    private final Map<LocataireId, Courant> courants;
    private final Map<LocataireId, Map<String, X509Certificate>> declares;

    /** Clé privée et certificat (avec sa chaîne) qui scellent les nouvelles notes du tenant. */
    public record Courant(PrivateKey cle, X509Certificate certificat, List<X509Certificate> chaine) {

        public Courant {
            chaine = List.copyOf(chaine);
        }

        @Override
        public String toString() {
            return "Courant[" + identifiant(certificat) + "]";
        }
    }

    private MagasinCertificats(Map<LocataireId, Courant> courants, Map<LocataireId, Map<String, X509Certificate>> declares) {
        this.courants = Map.copyOf(courants);
        this.declares = Map.copyOf(declares);
    }

    /** Magasin décrit par le JSON du coffre ; vide : aucun tenant. */
    public static MagasinCertificats lire(String json) {
        if (json.isBlank()) {
            return new MagasinCertificats(Map.of(), Map.of());
        }
        Map<LocataireId, Courant> courants = new HashMap<>();
        Map<LocataireId, Map<String, X509Certificate>> declares = new HashMap<>();
        JsonNode racine = JsonMapper.builder().build().readTree(json);
        racine.properties().forEach(entree -> {
            LocataireId locataire = new LocataireId(UUID.fromString(entree.getKey()));
            Courant courant = courant(entree.getValue());
            Map<String, X509Certificate> parIdentifiant = new HashMap<>();
            parIdentifiant.put(identifiant(courant.certificat()), courant.certificat());
            entree.getValue().path("retires").forEach(retire -> {
                X509Certificate certificat = certificat(Base64.getDecoder().decode(retire.asString()));
                parIdentifiant.put(identifiant(certificat), certificat);
            });
            courants.put(locataire, courant);
            declares.put(locataire, Collections.unmodifiableMap(parIdentifiant));
        });
        return new MagasinCertificats(courants, declares);
    }

    public Optional<Courant> courant(LocataireId locataire) {
        return Optional.ofNullable(courants.get(locataire));
    }

    /** Certificat déclaré (courant ou retiré) du tenant, par son identifiant. */
    public Optional<X509Certificate> declare(LocataireId locataire, String identifiant) {
        return Optional.ofNullable(declares.getOrDefault(locataire, Map.of()).get(identifiant));
    }

    /** Début (32 caractères hexadécimaux) de l'empreinte SHA-256 du certificat encodé. */
    public static String identifiant(X509Certificate certificat) {
        try {
            byte[] empreinte = MessageDigest.getInstance("SHA-256").digest(certificat.getEncoded());
            return HexFormat.of().formatHex(empreinte).substring(0, CARACTERES_IDENTIFIANT);
        } catch (GeneralSecurityException impossible) {
            throw new IllegalStateException("Empreinte du certificat impossible", impossible);
        }
    }

    private static Courant courant(JsonNode entree) {
        char[] motDePasse = entree.path("motDePasse").asString("").toCharArray();
        try {
            KeyStore magasin = KeyStore.getInstance("PKCS12");
            magasin.load(new ByteArrayInputStream(Base64.getDecoder().decode(entree.path("pkcs12").asString(""))), motDePasse);
            String alias = Collections.list(magasin.aliases()).stream().filter(nom -> estCle(magasin, nom)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Aucune clé dans le PKCS#12"));
            List<X509Certificate> chaine = new ArrayList<>();
            for (java.security.cert.Certificate maillon : magasin.getCertificateChain(alias)) {
                chaine.add((X509Certificate) maillon);
            }
            return new Courant((PrivateKey) magasin.getKey(alias, motDePasse), chaine.getFirst(), chaine);
        } catch (IOException | GeneralSecurityException illisible) {
            throw new IllegalStateException("Certificat de l'établissement illisible", illisible);
        }
    }

    private static boolean estCle(KeyStore magasin, String alias) {
        try {
            return magasin.isKeyEntry(alias);
        } catch (GeneralSecurityException illisible) {
            return false;
        }
    }

    private static X509Certificate certificat(byte[] encode) {
        try {
            return (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(encode));
        } catch (CertificateException illisible) {
            throw new IllegalStateException("Certificat retiré illisible", illisible);
        }
    }
}
