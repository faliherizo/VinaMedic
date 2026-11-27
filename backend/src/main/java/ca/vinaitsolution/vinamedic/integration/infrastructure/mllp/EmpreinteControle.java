package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Empreinte de MSH-10 pour le journal (ST-15 règle 8) : seize caractères hexadécimaux, algorithme désigné à la construction. */
public record EmpreinteControle(String algorithme) {

    public static final EmpreinteControle SHA_256 = new EmpreinteControle("SHA-256");
    private static final int LONGUEUR = 16;

    public String de(String controle) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(controle.getBytes(StandardCharsets.UTF_8)))
                    .substring(0, LONGUEUR);
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("Algorithme d'empreinte indisponible : " + algorithme, absent);
        }
    }
}
