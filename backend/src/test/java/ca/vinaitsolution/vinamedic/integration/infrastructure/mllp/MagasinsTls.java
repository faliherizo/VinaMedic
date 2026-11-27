package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.List;

/**
 * Magasins TLS générés au lancement de la suite par le {@code keytool} du JDK (jamais versionnés) : clés du serveur et du client,
 * confiance croisée (le serveur fait confiance au certificat du client, le client à celui du serveur).
 */
record MagasinsTls(Path serveur, Path confianceServeur, Path client, Path confianceClient) {

    static final String MOT_DE_PASSE = "magasin-de-test";

    static MagasinsTls generer(Path dossier) throws IOException, InterruptedException {
        MagasinsTls magasins = new MagasinsTls(dossier.resolve("serveur.p12"), dossier.resolve("confiance-serveur.p12"),
                dossier.resolve("client.p12"), dossier.resolve("confiance-client.p12"));
        paire(magasins.serveur(), "serveur", dossier.resolve("serveur.cer"));
        paire(magasins.client(), "client", dossier.resolve("client.cer"));
        importer(magasins.confianceServeur(), "client", dossier.resolve("client.cer"));
        importer(magasins.confianceClient(), "serveur", dossier.resolve("serveur.cer"));
        return magasins;
    }

    /** Contexte du client : avec son certificat si {@code avecCertificat}, sinon seulement la confiance envers le serveur. */
    SSLContext contexteClient(boolean avecCertificat) throws IOException, GeneralSecurityException {
        TrustManagerFactory confiance = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        confiance.init(charger(confianceClient()));
        KeyManagerFactory cles = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        cles.init(charger(client()), MOT_DE_PASSE.toCharArray());
        SSLContext contexte = SSLContext.getInstance("TLS");
        contexte.init(avecCertificat ? cles.getKeyManagers() : null, confiance.getTrustManagers(), null);
        return contexte;
    }

    private static KeyStore charger(Path chemin) throws IOException, GeneralSecurityException {
        KeyStore magasin = KeyStore.getInstance("PKCS12");
        try (InputStream flux = Files.newInputStream(chemin)) {
            magasin.load(flux, MOT_DE_PASSE.toCharArray());
        }
        return magasin;
    }

    private static void paire(Path magasin, String alias, Path certificat) throws IOException, InterruptedException {
        keytool("-genkeypair", "-alias", alias, "-keyalg", "EC", "-groupname", "secp256r1", "-dname", "CN=localhost", "-validity", "2",
                "-ext", "SAN=dns:localhost,ip:127.0.0.1", "-keystore", magasin.toString(), "-storetype", "PKCS12", "-storepass", MOT_DE_PASSE);
        keytool("-exportcert", "-alias", alias, "-keystore", magasin.toString(), "-storepass", MOT_DE_PASSE, "-file", certificat.toString());
    }

    private static void importer(Path magasin, String alias, Path certificat) throws IOException, InterruptedException {
        keytool("-importcert", "-noprompt", "-alias", alias, "-file", certificat.toString(), "-keystore", magasin.toString(),
                "-storetype", "PKCS12", "-storepass", MOT_DE_PASSE);
    }

    private static void keytool(String... arguments) throws IOException, InterruptedException {
        List<String> commande = new java.util.ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "keytool").toString()));
        commande.addAll(List.of(arguments));
        Process processus = new ProcessBuilder(commande).redirectErrorStream(true).start();
        String sortie = new String(processus.getInputStream().readAllBytes());
        if (processus.waitFor() != 0) {
            throw new IllegalStateException("keytool en échec : " + sortie);
        }
    }
}
