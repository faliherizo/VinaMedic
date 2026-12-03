package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.KeyStoreException;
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

    /** Clé privée et certificat (avec sa chaîne et son identifiant) qui scellent les nouvelles notes du tenant. */
    public record Courant(PrivateKey cle, X509Certificate certificat, List<X509Certificate> chaine, String identifiant) {

        public Courant {
            chaine = List.copyOf(chaine);
        }

        @Override
        public String toString() {
            return "Courant[" + identifiant + "]";
        }
    }

    /** Magasin déjà décodé : courants et certificats déclarés par identifiant, par tenant. */
    MagasinCertificats(Map<LocataireId, Courant> courants, Map<LocataireId, Map<String, X509Certificate>> declares) {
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
            parIdentifiant.put(courant.identifiant(), courant.certificat());
            entree.getValue().path("retires").forEach(retire -> {
                byte[] encode = Base64.getDecoder().decode(retire.asString());
                parIdentifiant.put(identifiant(encode), certificat(encode));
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
    public static String identifiant(byte[] encode) {
        return HexFormat.of().formatHex(Empreintes.sha256(encode)).substring(0, CARACTERES_IDENTIFIANT);
    }

    private static Courant courant(JsonNode entree) {
        char[] motDePasse = entree.path("motDePasse").asString("").toCharArray();
        try {
            KeyStore magasin = KeyStore.getInstance("PKCS12");
            magasin.load(new ByteArrayInputStream(Base64.getDecoder().decode(entree.path("pkcs12").asString(""))), motDePasse);
            String alias = aliasDeCle(magasin);
            List<X509Certificate> chaine = new ArrayList<>();
            for (java.security.cert.Certificate maillon : magasin.getCertificateChain(alias)) {
                chaine.add((X509Certificate) maillon);
            }
            return new Courant((PrivateKey) magasin.getKey(alias, motDePasse), chaine.getFirst(), chaine,
                    identifiant(chaine.getFirst().getEncoded()));
        } catch (IOException | GeneralSecurityException illisible) {
            throw new IllegalStateException("Certificat de l'établissement illisible", illisible);
        }
    }

    /** Premier alias porteur d'une clé privée du PKCS#12 chargé. */
    private static String aliasDeCle(KeyStore magasin) throws KeyStoreException {
        for (String alias : Collections.list(magasin.aliases())) {
            if (magasin.isKeyEntry(alias)) {
                return alias;
            }
        }
        throw new IllegalStateException("Aucune clé dans le PKCS#12");
    }

    private static X509Certificate certificat(byte[] encode) {
        try {
            return (X509Certificate) CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(encode));
        } catch (CertificateException illisible) {
            throw new IllegalStateException("Certificat retiré illisible", illisible);
        }
    }
}
