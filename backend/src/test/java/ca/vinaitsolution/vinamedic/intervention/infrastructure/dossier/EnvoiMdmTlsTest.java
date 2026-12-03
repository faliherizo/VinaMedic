package ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier;

import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentDeposeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier.adaptateur.EnvoiMdmMllpAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesDepotsNotes;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocket;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dépôt HL7 par MLLP sur TLS (VM-13c, ADR 0060) : le moteur présente un certificat d'essai (généré au lancement par keytool, jamais
 * versionné) que le client reconnaît ; le nom (adresse) est vérifié, la trame passe chiffrée et l'accusé est lu.
 */
class EnvoiMdmTlsTest {

    private static final String MOT_DE_PASSE = "magasin-de-test";
    private static final DocumentDeposeVue DOCUMENT = DocumentsDeposes.original();

    @TempDir
    static Path dossier;

    private static SSLServerSocket moteur;
    private static SSLContext client;

    @BeforeAll
    static void generer() throws IOException, InterruptedException, GeneralSecurityException {
        Path magasin = dossier.resolve("moteur.p12");
        Path certificat = dossier.resolve("moteur.cer");
        Path confiance = dossier.resolve("confiance.p12");
        keytool("-genkeypair", "-alias", "moteur", "-keyalg", "EC", "-groupname", "secp256r1", "-dname", "CN=localhost", "-validity", "2",
                "-ext", "SAN=dns:localhost,ip:127.0.0.1", "-keystore", magasin.toString(), "-storetype", "PKCS12", "-storepass", MOT_DE_PASSE);
        keytool("-exportcert", "-alias", "moteur", "-keystore", magasin.toString(), "-storepass", MOT_DE_PASSE, "-file", certificat.toString());
        keytool("-importcert", "-noprompt", "-alias", "moteur", "-file", certificat.toString(), "-keystore", confiance.toString(),
                "-storetype", "PKCS12", "-storepass", MOT_DE_PASSE);
        KeyManagerFactory cles = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        cles.init(charger(magasin), MOT_DE_PASSE.toCharArray());
        SSLContext serveur = SSLContext.getInstance("TLS");
        serveur.init(cles.getKeyManagers(), null, null);
        moteur = (SSLServerSocket) serveur.getServerSocketFactory().createServerSocket(0, 1, InetAddress.getLoopbackAddress());
        TrustManagerFactory reconnus = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        reconnus.init(charger(confiance));
        client = SSLContext.getInstance("TLS");
        client.init(null, reconnus.getTrustManagers(), null);
    }

    @AfterAll
    static void arreter() throws IOException {
        moteur.close();
    }

    private static KeyStore charger(Path chemin) throws IOException, GeneralSecurityException {
        KeyStore magasin = KeyStore.getInstance("PKCS12");
        try (InputStream flux = Files.newInputStream(chemin)) {
            magasin.load(flux, MOT_DE_PASSE.toCharArray());
        }
        return magasin;
    }

    private static void keytool(String... arguments) throws IOException, InterruptedException {
        List<String> commande = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "keytool").toString()));
        commande.addAll(List.of(arguments));
        Process processus = new ProcessBuilder(commande).redirectErrorStream(true).start();
        processus.getInputStream().readAllBytes();
        assertThat(processus.waitFor()).isZero();
    }

    /** Le moteur lit la trame chiffrée (jusqu'à 0x1C 0x0D) puis accuse AA. */
    private static CompletableFuture<Void> accepterUnMessage() {
        return CompletableFuture.runAsync(() -> {
            try (Socket connexion = moteur.accept()) {
                InputStream entree = connexion.getInputStream();
                int octet = entree.read();
                while (octet != 0x1C && octet != -1) {
                    octet = entree.read();
                }
                entree.read();
                connexion.getOutputStream().write(("\u000BMSA|AA|" + MessageMdm.controle(DOCUMENT) + "\r\u001C\r")
                        .getBytes(StandardCharsets.UTF_8));
                connexion.getOutputStream().flush();
            } catch (IOException erreur) {
                Thread.currentThread().interrupt();
            }
        });
    }

    @Test
    void doitDeposerSurTlsAupresDUnMoteurReconnu() {
        // Arrange
        accepterUnMessage();
        EnvoiMdmMllpAdaptateur adaptateur = new EnvoiMdmMllpAdaptateur(new ProprietesDepotsNotes(List.of("127.0.0.0/8"), Duration.ofSeconds(2),
                Duration.ofSeconds(2), 1024, Duration.ofMinutes(1)), new HorlogeReglable(Instant.EPOCH), ZoneId.of("UTC"),
                client.getSocketFactory());

        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur.envoyer(new DestinationMllp("127.0.0.1", moteur.getLocalPort(), true), DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.accepte(MessageMdm.controle(DOCUMENT)));
    }
}
