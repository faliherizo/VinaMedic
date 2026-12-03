package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * Certificats d'établissement d'essai (VM-13d), générés par le keytool du JDK dans un dossier temporaire (jamais versionnés) : le
 * PKCS#12 (clé et certificat) et le certificat seul, en Base64, tels que le coffre les remet.
 */
public final class CertificatsEssai {

    public static final String MOT_DE_PASSE = "magasin-de-test";

    /** PKCS#12 et certificat DER, en Base64. */
    public record Certificat(String pkcs12, String der) {

        /** JSON du coffre pour un tenant : ce certificat courant et des certificats retirés. */
        public String coffre(UUID tenant, String... retires) {
            String liste = retires.length == 0 ? "" : "\"" + String.join("\",\"", retires) + "\"";
            return "{\"" + tenant + "\": {\"pkcs12\": \"" + pkcs12 + "\", \"motDePasse\": \"" + MOT_DE_PASSE + "\", \"retires\": [" + liste
                    + "]}}";
        }
    }

    private CertificatsEssai() {
    }

    /** Certificat d'établissement : algorithme de clé (RSA, EC), début de validité relatif ({@code -1d}, {@code +2d}) et durée. */
    public static Certificat generer(Path dossier, String algorithme, String debut, int jours) {
        String nom = "cachet-" + UUID.randomUUID();
        Path magasin = dossier.resolve(nom + ".p12");
        Path certificat = dossier.resolve(nom + ".cer");
        List<String> options = new ArrayList<>(List.of("-genkeypair", "-alias", "cachet", "-keyalg", algorithme, "-dname",
                "CN=CISSS de la Cote-Nord, O=Sante Quebec", "-startdate", debut, "-validity", String.valueOf(jours), "-keystore",
                magasin.toString(), "-storetype", "PKCS12", "-storepass", MOT_DE_PASSE));
        if ("EC".equals(algorithme)) {
            options.addAll(List.of("-groupname", "secp256r1"));
        }
        keytool(options);
        keytool(List.of("-exportcert", "-alias", "cachet", "-keystore", magasin.toString(), "-storepass", MOT_DE_PASSE, "-file",
                certificat.toString()));
        return new Certificat(base64(magasin), base64(certificat));
    }

    /** PKCS#12 qui ne contient qu'un certificat de confiance, sans clé. */
    public static String sansCle(Path dossier, Certificat certificat) {
        Path der = dossier.resolve("seul-" + UUID.randomUUID() + ".cer");
        Path magasin = dossier.resolve("confiance-" + UUID.randomUUID() + ".p12");
        ecrire(der, Base64.getDecoder().decode(certificat.der()));
        keytool(List.of("-importcert", "-noprompt", "-alias", "confiance", "-file", der.toString(), "-keystore", magasin.toString(),
                "-storetype", "PKCS12", "-storepass", MOT_DE_PASSE));
        return base64(magasin);
    }

    private static void keytool(List<String> arguments) {
        List<String> commande = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "keytool").toString()));
        commande.addAll(arguments);
        try {
            Process processus = new ProcessBuilder(commande).redirectErrorStream(true).start();
            String sortie = new String(processus.getInputStream().readAllBytes());
            if (processus.waitFor() != 0) {
                throw new IllegalStateException("keytool en échec : " + sortie);
            }
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrompu);
        }
    }

    private static String base64(Path fichier) {
        try {
            return Base64.getEncoder().encodeToString(Files.readAllBytes(fichier));
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        }
    }

    private static void ecrire(Path fichier, byte[] octets) {
        try {
            Files.write(fichier, octets);
        } catch (IOException erreur) {
            throw new IllegalStateException(erreur);
        }
    }
}
