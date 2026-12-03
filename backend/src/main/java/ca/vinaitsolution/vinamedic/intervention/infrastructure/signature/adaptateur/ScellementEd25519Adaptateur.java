package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesSignatureNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.ScelleurNotes;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters;
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters;
import org.bouncycastle.crypto.signers.Ed25519Signer;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Scellement des notes (ADR 0054) : empreinte SHA-256 de la forme canonique (UTF-8), sceau Ed25519 de cette empreinte par la clé de
 * la plateforme. L'identifiant d'une clé est le début de l'empreinte de sa clé publique : une note scellée par une clé retirée se
 * vérifie tant que cette clé publique reste déclarée. Scelleur de la stratégie {@code PLATEFORME}, toujours disponible.
 */
public final class ScellementEd25519Adaptateur implements ScelleurNotes {

    public static final String ALGORITHME = "Ed25519";
    /** En-tête DER d'une clé privée Ed25519 PKCS#8 (RFC 8410), suivi des 32 octets de la graine. */
    private static final byte[] ENTETE_PKCS8 = HexFormat.of().parseHex("302e020100300506032b657004220420");
    private static final int OCTETS_CLE = 32;
    private static final int CARACTERES_IDENTIFIANT = 16;

    private final Ed25519PrivateKeyParameters privee;
    private final String cleCourante;
    private final String publiqueCourante;
    private final Map<String, Ed25519PublicKeyParameters> publiques;

    private ScellementEd25519Adaptateur(Ed25519PrivateKeyParameters privee, Stream<Ed25519PublicKeyParameters> retirees) {
        this.privee = privee;
        Ed25519PublicKeyParameters publique = privee.generatePublicKey();
        this.cleCourante = identifiant(publique);
        this.publiqueCourante = Base64.getEncoder().encodeToString(publique.getEncoded());
        this.publiques = Stream.concat(Stream.of(publique), retirees)
                .collect(Collectors.toUnmodifiableMap(ScellementEd25519Adaptateur::identifiant, Function.identity(), (une, autre) -> une));
    }

    /** Clé du coffre exigée (hors développement local et essais). */
    public static ScellementEd25519Adaptateur exige(ProprietesSignatureNotes proprietes) {
        if (proprietes.clePrivee().isBlank()) {
            throw new IllegalStateException("Clé de signature des notes absente : VINAMEDIC_NOTES_CLE_SIGNATURE");
        }
        return depuis(proprietes);
    }

    /** Clé fournie, sinon une paire éphémère générée maintenant (développement local et essais). */
    public static ScellementEd25519Adaptateur depuis(ProprietesSignatureNotes proprietes) {
        Ed25519PrivateKeyParameters privee = proprietes.clePrivee().isBlank()
                ? new Ed25519PrivateKeyParameters(new SecureRandom()) : lire(proprietes.clePrivee());
        return new ScellementEd25519Adaptateur(privee, proprietes.clesRetirees().stream().map(ScellementEd25519Adaptateur::publique));
    }

    @Override
    public StrategieSignature strategie() {
        return StrategieSignature.PLATEFORME;
    }

    @Override
    public boolean reconnait(Scelle scelle) {
        return ALGORITHME.equals(scelle.algorithme());
    }

    @Override
    public Scelle sceller(LocataireId locataire, String formeCanonique) {
        return sceller(formeCanonique);
    }

    @Override
    public boolean estIntegre(LocataireId locataire, String formeCanonique, Scelle scelle) {
        return estIntegre(formeCanonique, scelle);
    }

    /** La clé de la plateforme sert tous les tenants. */
    @Override
    public void exigerDisponible(LocataireId locataire) {
        // Rien à exiger : la plateforme scelle toujours.
    }

    public Scelle sceller(String formeCanonique) {
        String empreinte = empreinte(formeCanonique);
        Ed25519Signer signataire = new Ed25519Signer();
        signataire.init(true, privee);
        byte[] octets = empreinte.getBytes(StandardCharsets.US_ASCII);
        signataire.update(octets, 0, octets.length);
        return new Scelle(empreinte, Base64.getEncoder().encodeToString(signataire.generateSignature()), ALGORITHME, cleCourante);
    }

    public boolean estIntegre(String formeCanonique, Scelle scelle) {
        Optional<Ed25519PublicKeyParameters> publique = Optional.ofNullable(publiques.get(scelle.cle()))
                .filter(cle -> ALGORITHME.equals(scelle.algorithme()));
        if (publique.isEmpty() || !empreinte(formeCanonique).equals(scelle.empreinte())) {
            return false;
        }
        Ed25519Signer verificateur = new Ed25519Signer();
        verificateur.init(false, publique.get());
        byte[] octets = scelle.empreinte().getBytes(StandardCharsets.US_ASCII);
        verificateur.update(octets, 0, octets.length);
        return Base64Strict.decoder(scelle.sceau()).map(verificateur::verifySignature).orElse(false);
    }

    /** Identifiant de la clé courante (16 caractères hexadécimaux). */
    public String cleCourante() {
        return cleCourante;
    }

    /** Clé publique courante (32 octets, Base64) : à déclarer parmi les clés retirées après une rotation. */
    public String publiqueCourante() {
        return publiqueCourante;
    }

    private static String empreinte(String formeCanonique) {
        byte[] octets = formeCanonique.getBytes(StandardCharsets.UTF_8);
        SHA256Digest sha256 = new SHA256Digest();
        sha256.update(octets, 0, octets.length);
        byte[] resultat = new byte[sha256.getDigestSize()];
        sha256.doFinal(resultat, 0);
        return HexFormat.of().formatHex(resultat);
    }

    private static String identifiant(Ed25519PublicKeyParameters publique) {
        return empreinte(Base64.getEncoder().encodeToString(publique.getEncoded())).substring(0, CARACTERES_IDENTIFIANT);
    }

    private static Ed25519PrivateKeyParameters lire(String base64) {
        byte[] der = Base64Strict.decoder(base64.strip()).orElseThrow(ScellementEd25519Adaptateur::illisible);
        boolean estPkcs8 = der.length == ENTETE_PKCS8.length + OCTETS_CLE
                && Arrays.equals(Arrays.copyOf(der, ENTETE_PKCS8.length), ENTETE_PKCS8);
        if (!estPkcs8) {
            throw illisible();
        }
        return new Ed25519PrivateKeyParameters(der, ENTETE_PKCS8.length);
    }

    private static Ed25519PublicKeyParameters publique(String base64) {
        return Base64Strict.decoder(base64.strip()).filter(octets -> octets.length == OCTETS_CLE)
                .map(octets -> new Ed25519PublicKeyParameters(octets, 0)).orElseThrow(ScellementEd25519Adaptateur::illisible);
    }

    private static IllegalStateException illisible() {
        return new IllegalStateException("Clé des notes illisible (Ed25519 attendue : PKCS#8 pour la privée, 32 octets pour une publique)");
    }

    /** Décodage Base64 qui rend vide au lieu de lever. */
    private static final class Base64Strict {

        private Base64Strict() {
        }

        static Optional<byte[]> decoder(String base64) {
            try {
                return Optional.of(Base64.getDecoder().decode(base64));
            } catch (IllegalArgumentException invalide) {
                return Optional.empty();
            }
        }
    }
}
