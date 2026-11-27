package ca.vinaitsolution.vinamedic.patient.infrastructure.chiffrement.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.port.ChiffrementIdentifiants;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.Empreinte;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;
import ca.vinaitsolution.vinamedic.patient.infrastructure.proprietes.ProprietesChiffrement;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;

/**
 * AES-256-GCM et HMAC-SHA-256 avec des clés propres à chaque tenant, dérivées (HKDF, RFC 5869) des clés maîtresses. Tenant et
 * type sont des données authentifiées : une valeur déplacée vers un autre tenant ou un autre type échoue au déchiffrement.
 * L'effacement cryptographique d'un seul tenant (ENF-029) exigera une clé maîtresse dédiée par tenant dans le coffre (MT-09).
 */
@Component
public class ChiffrementIdentifiantsAdaptateur implements ChiffrementIdentifiants {

    static final String CONTEXTE_CHIFFREMENT = "vinamedic/identifiant-patient/chiffrement/v1";
    static final String CONTEXTE_EMPREINTE = "vinamedic/identifiant-patient/empreinte/v1";
    private static final String HMAC = "HmacSHA256";
    private static final String AES_GCM = "AES/GCM/NoPadding";
    private static final int OCTETS_VECTEUR = 12;
    private static final int BITS_ETIQUETTE = 128;

    private final byte[] cleMaitresse;
    private final byte[] cleEmpreinte;
    private final SecureRandom aleatoire = new SecureRandom();

    public ChiffrementIdentifiantsAdaptateur(ProprietesChiffrement proprietes) {
        this.cleMaitresse = proprietes.octetsCleMaitresse();
        this.cleEmpreinte = proprietes.octetsCleEmpreinte();
    }

    @Override
    public ValeurChiffree chiffrer(LocataireId locataire, TypeIdentifiantRef type, String valeurNormalisee) {
        byte[] vecteur = new byte[OCTETS_VECTEUR];
        aleatoire.nextBytes(vecteur);
        byte[] chiffre = executer(Cipher.ENCRYPT_MODE, new Contexte(locataire, type), vecteur,
                valeurNormalisee.getBytes(StandardCharsets.UTF_8));
        byte[] resultat = ByteBuffer.allocate(vecteur.length + chiffre.length).put(vecteur).put(chiffre).array();
        return new ValeurChiffree(Base64.getEncoder().encodeToString(resultat));
    }

    @Override
    public Empreinte empreinte(LocataireId locataire, TypeIdentifiantRef type, String valeurNormalisee) {
        byte[] cle = deriver(cleEmpreinte, locataire, CONTEXTE_EMPREINTE);
        byte[] message = (type.valeur() + ":" + valeurNormalisee).getBytes(StandardCharsets.UTF_8);
        return new Empreinte(Base64.getEncoder().encodeToString(hmac(cle, message)));
    }

    @Override
    public String dechiffrer(LocataireId locataire, TypeIdentifiantRef type, ValeurChiffree valeur) {
        byte[] octets = Base64.getDecoder().decode(valeur.encodee());
        byte[] vecteur = Arrays.copyOfRange(octets, 0, OCTETS_VECTEUR);
        byte[] chiffre = Arrays.copyOfRange(octets, OCTETS_VECTEUR, octets.length);
        return new String(executer(Cipher.DECRYPT_MODE, new Contexte(locataire, type), vecteur, chiffre),
                StandardCharsets.UTF_8);
    }

    private byte[] executer(int mode, Contexte contexte, byte[] vecteur, byte[] donnees) {
        return cryptographie(() -> {
            Cipher chiffreur = Cipher.getInstance(AES_GCM);
            chiffreur.init(mode, new SecretKeySpec(deriver(cleMaitresse, contexte.locataire(), CONTEXTE_CHIFFREMENT),
                    "AES"), new GCMParameterSpec(BITS_ETIQUETTE, vecteur));
            chiffreur.updateAAD(donneesAssociees(contexte));
            return chiffreur.doFinal(donnees);
        });
    }

    private static byte[] donneesAssociees(Contexte contexte) {
        return ByteBuffer.allocate(Long.BYTES * 4).put(octets(contexte.locataire().valeur()))
                .put(octets(contexte.type().valeur())).array();
    }

    /** HKDF-SHA-256 : extraction avec le tenant pour sel, expansion avec le contexte d'usage (une clé par usage). */
    private static byte[] deriver(byte[] cleMaitresse, LocataireId locataire, String contexte) {
        byte[] pseudoAleatoire = hmac(octets(locataire.valeur()), cleMaitresse);
        byte[] information = (contexte + '\u0001').getBytes(StandardCharsets.UTF_8);
        return hmac(pseudoAleatoire, information);
    }

    private static byte[] hmac(byte[] cle, byte[] message) {
        return cryptographie(() -> {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(cle, HMAC));
            return mac.doFinal(message);
        });
    }

    /** Un seul point de traduction des erreurs cryptographiques (clé, étiquette d'authenticité, algorithme). */
    private static byte[] cryptographie(Operation operation) {
        try {
            return operation.executer();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Échec cryptographique sur un identifiant patient", exception);
        }
    }

    private static byte[] octets(UUID uuid) {
        return ByteBuffer.allocate(Long.BYTES * 2).putLong(uuid.getMostSignificantBits())
                .putLong(uuid.getLeastSignificantBits()).array();
    }

    /** Opération JCA qui peut échouer. */
    @FunctionalInterface
    private interface Operation {
        byte[] executer() throws GeneralSecurityException;
    }

    /** Tenant et type d'une opération : clé dérivée et données authentifiées. */
    private record Contexte(LocataireId locataire, TypeIdentifiantRef type) {
    }
}
