package ca.vinaitsolution.vinamedic.integration.infrastructure.chiffrement.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.proprietes.ProprietesChiffrement;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ContenuIndechiffrable;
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
 * AES-256-GCM du contenu d'un message en quarantaine (VM-04, ADR 0042) : clé dérivée (HKDF-SHA-256, RFC 5869) de la clé maîtresse
 * pour le tenant et l'usage {@value #CONTEXTE}, vecteur aléatoire de 96 bits par chiffrement, tenant et message en données
 * authentifiées — un contenu copié vers un autre message ou un autre tenant ne se déchiffre pas. Le texte conservé porte la
 * version de la clé ({@value #VERSION}) en préfixe : une rotation ajoutera une version sans rendre l'ancienne illisible.
 */
@Component
public class ChiffrementQuarantaineAdaptateur {

    static final String CONTEXTE = "vinamedic/integration/quarantaine/v1";
    static final String VERSION = "v1:";
    private static final String HMAC = "HmacSHA256";
    private static final String AES_GCM = "AES/GCM/NoPadding";
    private static final int OCTETS_VECTEUR = 12;
    private static final int BITS_ETIQUETTE = 128;

    private final byte[] cleMaitresse;
    private final SecureRandom aleatoire = new SecureRandom();

    public ChiffrementQuarantaineAdaptateur(ProprietesChiffrement proprietes) {
        this.cleMaitresse = proprietes.octetsCleMaitresse();
    }

    public String chiffrer(LocataireId locataire, MessageId message, String contenu) {
        byte[] vecteur = new byte[OCTETS_VECTEUR];
        aleatoire.nextBytes(vecteur);
        byte[] chiffre = executer(Cipher.ENCRYPT_MODE, new Contexte(locataire, message), vecteur,
                contenu.getBytes(StandardCharsets.UTF_8));
        return VERSION + Base64.getEncoder().encodeToString(ByteBuffer.allocate(vecteur.length + chiffre.length).put(vecteur)
                .put(chiffre).array());
    }

    /** @throws ContenuIndechiffrable version inconnue, encodage invalide, clé ou données authentifiées différentes */
    public String dechiffrer(LocataireId locataire, MessageId message, String conserve) {
        if (!conserve.startsWith(VERSION)) {
            throw new ContenuIndechiffrable();
        }
        byte[] octets;
        try {
            octets = Base64.getDecoder().decode(conserve.substring(VERSION.length()));
        } catch (IllegalArgumentException illisible) {
            throw new ContenuIndechiffrable();
        }
        if (octets.length <= OCTETS_VECTEUR) {
            throw new ContenuIndechiffrable();
        }
        byte[] vecteur = Arrays.copyOfRange(octets, 0, OCTETS_VECTEUR);
        byte[] chiffre = Arrays.copyOfRange(octets, OCTETS_VECTEUR, octets.length);
        return new String(executer(Cipher.DECRYPT_MODE, new Contexte(locataire, message), vecteur, chiffre),
                StandardCharsets.UTF_8);
    }

    private byte[] executer(int mode, Contexte contexte, byte[] vecteur, byte[] donnees) {
        return cryptographie(() -> {
            Cipher chiffreur = Cipher.getInstance(AES_GCM);
            chiffreur.init(mode, new SecretKeySpec(deriver(contexte.locataire()), "AES"),
                    new GCMParameterSpec(BITS_ETIQUETTE, vecteur));
            chiffreur.updateAAD(ByteBuffer.allocate(Long.BYTES * 4).put(octets(contexte.locataire().valeur()))
                    .put(octets(contexte.message().valeur())).array());
            return chiffreur.doFinal(donnees);
        });
    }

    /** HKDF-SHA-256 : extraction avec le tenant pour sel, expansion avec le contexte d'usage. */
    private byte[] deriver(LocataireId locataire) {
        byte[] pseudoAleatoire = hmac(octets(locataire.valeur()), cleMaitresse);
        return hmac(pseudoAleatoire, (CONTEXTE + '\u0001').getBytes(StandardCharsets.UTF_8));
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
            throw new ContenuIndechiffrable();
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

    /** Tenant et message d'une opération : clé dérivée et données authentifiées. */
    private record Contexte(LocataireId locataire, MessageId message) {
    }
}
