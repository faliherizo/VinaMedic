package ca.vinaitsolution.vinamedic.identite.infrastructure.empreinte.adaptateur;

import ca.vinaitsolution.vinamedic.identite.application.port.EmpreinteJournalAcces;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Empreinte du journal des accès (EF-34, VM-21) : algorithme désigné à la construction (SHA-256 en production). */
public class EmpreinteJournalAccesAdaptateur implements EmpreinteJournalAcces {

    public static final String SHA_256 = "SHA-256";

    private final String algorithme;

    public EmpreinteJournalAccesAdaptateur(String algorithme) {
        this.algorithme = algorithme;
    }

    @Override
    public String empreinte(String texte) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(texte.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("algorithme d'empreinte indisponible : " + algorithme, absent);
        }
    }
}
