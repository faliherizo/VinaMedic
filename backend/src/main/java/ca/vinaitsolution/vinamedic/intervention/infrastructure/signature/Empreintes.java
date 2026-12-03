package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature;

import org.bouncycastle.crypto.digests.SHA256Digest;

/**
 * Empreinte SHA-256 du cachet de l'établissement (VM-13d) par l'implémentation de BouncyCastle, toujours présente : aucune
 * indisponibilité d'algorithme à traiter (contrairement à {@code MessageDigest.getInstance}).
 */
public final class Empreintes {

    private Empreintes() {
    }

    public static byte[] sha256(byte[] donnees) {
        SHA256Digest condensat = new SHA256Digest();
        condensat.update(donnees, 0, donnees.length);
        byte[] empreinte = new byte[condensat.getDigestSize()];
        condensat.doFinal(empreinte, 0);
        return empreinte;
    }
}
