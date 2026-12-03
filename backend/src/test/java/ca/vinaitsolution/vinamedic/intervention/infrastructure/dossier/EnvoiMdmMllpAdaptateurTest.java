package ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier;

import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentDeposeVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier.adaptateur.EnvoiMdmMllpAdaptateur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesDepotsNotes;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dépôt HL7 par MLLP (VM-13c, ADR 0060) contre un moteur d'interface simulé sur la boucle locale : accusé AA ou AE, flux clos, délai
 * dépassé, port fermé, TLS face à un moteur en clair, hôte hors des réseaux permis, document trop volumineux. Aucun échec ne lève.
 */
class EnvoiMdmMllpAdaptateurTest {

    private static final Duration COURT = Duration.ofMillis(500);
    private static final DocumentDeposeVue DOCUMENT = DocumentsDeposes.original();

    private ServerSocket moteur;

    @AfterEach
    void arreter() throws IOException {
        if (moteur != null) {
            moteur.close();
        }
    }

    private static EnvoiMdmMllpAdaptateur adaptateur(List<String> reseaux, int octetsMaximum) {
        return EnvoiMdmMllpAdaptateur.parDefaut(new ProprietesDepotsNotes(reseaux, COURT, COURT, octetsMaximum, Duration.ofMinutes(1)),
                new HorlogeReglable(Instant.parse("2026-12-02T15:10:00Z")), ZoneId.of("America/Toronto"));
    }

    private static EnvoiMdmMllpAdaptateur adaptateur() {
        return adaptateur(List.of("127.0.0.0/8"), 1024);
    }

    /** Moteur simulé : lit une trame MLLP (fin 0x1C 0x0D comprise) et rend la réponse calculée (null : ne répond pas, ferme proprement). */
    private CompletableFuture<String> moteur(UnaryOperator<String> reponse) throws IOException {
        moteur = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        return CompletableFuture.supplyAsync(() -> {
            try (Socket client = moteur.accept()) {
                String recu = lireTrame(client.getInputStream());
                String rendue = reponse.apply(recu);
                if (rendue != null) {
                    OutputStream sortie = client.getOutputStream();
                    sortie.write(0x0B);
                    sortie.write(rendue.getBytes(StandardCharsets.UTF_8));
                    sortie.write(new byte[] {0x1C, 0x0D});
                    sortie.flush();
                }
                return recu;
            } catch (IOException erreur) {
                return "";
            }
        });
    }

    private static String lireTrame(InputStream entree) throws IOException {
        ByteArrayOutputStream lu = new ByteArrayOutputStream();
        int octet = entree.read();
        while (octet != 0x1C && octet != -1) {
            if (octet != 0x0B) {
                lu.write(octet);
            }
            octet = entree.read();
        }
        entree.read();
        return lu.toString(StandardCharsets.UTF_8);
    }

    private DestinationMllp destination(boolean estTls) {
        return new DestinationMllp("127.0.0.1", moteur.getLocalPort(), estTls);
    }

    private static String accuse(String code) {
        return "MSH|^~\\&|DCI|CISSS|VINAMEDIC|VINAMEDIC|20261202101000||ACK^T02^ACK|A1|P|2.5\rMSA|" + code + "|"
                + MessageMdm.controle(DOCUMENT) + "\r";
    }

    @Test
    void doitDeposerALAccuseAaDuMoteurEtLuiRemettreLeMdm() throws Exception {
        // Arrange
        CompletableFuture<String> recu = moteur(message -> accuse("AA"));

        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur().envoyer(destination(false), DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.accepte(MessageMdm.controle(DOCUMENT)));
        assertThat(recu.get()).startsWith("MSH|^~\\&|VINAMEDIC").contains("MDM^T02^MDM_T02", "OBX|1|ED|", "Base64^JVBERg==");
    }

    @Test
    void doitRendreLeRefusDuMoteur() throws Exception {
        // Arrange
        moteur(message -> accuse("AE"));

        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur().envoyer(destination(false), DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.refuse("accuse-AE"));
    }

    @Test
    void doitTenirPourIllisibleUnMoteurQuiFermeSansAccuser() throws Exception {
        // Arrange
        moteur(message -> null);

        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur().envoyer(destination(false), DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.ACCUSE_ILLISIBLE));
    }

    @Test
    void doitAbandonnerAuDelaiDAccuse() throws Exception {
        // Arrange
        moteur(message -> {
            sommeil();
            return accuse("AA");
        });

        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur().envoyer(destination(false), DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.DELAI_DEPASSE));
    }

    private static void sommeil() {
        try {
            Thread.sleep(COURT.multipliedBy(3).toMillis());
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void doitSignalerUnPortFerme() throws Exception {
        // Arrange
        moteur = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        DestinationMllp ferme = destination(false);
        moteur.close();

        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur().envoyer(ferme, DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.CONNEXION_IMPOSSIBLE));
    }

    @Test
    void doitRefuserUnMoteurQuiRepondEnClairALaNegociationTls() throws Exception {
        // Arrange
        moteurEnClair();

        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur().envoyer(destination(true), DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.CONNEXION_IMPOSSIBLE));
    }

    /** Moteur en clair : répond aussitôt du texte, sans lire, puis ferme (la négociation TLS ne peut aboutir). */
    private void moteurEnClair() throws IOException {
        moteur = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        CompletableFuture.runAsync(() -> {
            try (Socket client = moteur.accept()) {
                client.getOutputStream().write("MSH|texte en clair\r".getBytes(StandardCharsets.US_ASCII));
                client.getOutputStream().flush();
            } catch (IOException erreur) {
                Thread.currentThread().interrupt();
            }
        });
    }

    @Test
    void doitNeRienEnvoyerHorsDesReseauxPermis() throws Exception {
        // Arrange
        moteur(message -> accuse("AA"));
        DestinationMllp boucle = destination(false);

        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur(List.of("10.0.0.0/8"), 1024).envoyer(boucle, DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.DESTINATION_NON_PERMISE));
    }

    @Test
    void doitRefuserUnHoteInconnu() {
        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur().envoyer(new DestinationMllp("moteur.invalid", 2575, false), DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.DESTINATION_NON_PERMISE));
    }

    @Test
    void doitRefuserUnDocumentTropVolumineuxAvantToutEnvoi() {
        // Act
        EnvoiDossierUsager.Accuse accuse = adaptateur(List.of("127.0.0.0/8"), 2).envoyer(new DestinationMllp("127.0.0.1", 1, false),
                DOCUMENT);

        // Assert
        assertThat(accuse).isEqualTo(EnvoiDossierUsager.Accuse.refuse(EnvoiDossierUsager.DOCUMENT_TROP_VOLUMINEUX));
    }

    @Test
    void doitAppliquerLesValeursParDefautDesProprietes() {
        // Act
        ProprietesDepotsNotes proprietes = new ProprietesDepotsNotes(null, null, null, 0, null);

        // Assert
        assertThat(proprietes).isEqualTo(new ProprietesDepotsNotes(List.of(), Duration.ofSeconds(5), Duration.ofSeconds(15),
                5 * 1024 * 1024, Duration.ofMinutes(1)));
    }
}
