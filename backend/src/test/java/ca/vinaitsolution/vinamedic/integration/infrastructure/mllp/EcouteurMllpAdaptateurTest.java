package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.vue.EcouteurVue;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.ReceptionTransportBanc;
import ca.vinaitsolution.vinamedic.integration.infrastructure.mllp.adaptateur.EcouteurMllpAdaptateur;
import ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes.ProprietesMllp;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.util.unit.DataSize;

import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Écouteurs MLLP sur de vrais sockets, ports éphémères (ST-15 : CA-1, CA-3 à CA-9, CA-T, règles 3 et 9) ; la réception est celle de ST-01
 * sur doublures en mémoire. Les magasins TLS sont générés au lancement de la suite.
 */
class EcouteurMllpAdaptateurTest {

    private static final String CONNECTEUR = "CLINIBASE-HULL";
    private static final List<String> BOUCLE = List.of("127.0.0.0/8");
    private static final ProprietesMllp.Tls CLAIR = new ProprietesMllp.Tls(false, null, null, null, null, null);
    private static MagasinsTls magasins;

    private final ReceptionTransportBanc banc = new ReceptionTransportBanc();
    private final SimpleMeterRegistry mesures = new SimpleMeterRegistry();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private EcouteurMllpAdaptateur adaptateur;

    @BeforeAll
    static void genererLesMagasins(@TempDir Path dossier) throws IOException, InterruptedException {
        magasins = MagasinsTls.generer(dossier);
    }

    private final List<AutoCloseable> ressources = new java.util.concurrent.CopyOnWriteArrayList<>();

    @AfterEach
    void arreter() throws Exception {
        for (AutoCloseable ressource : ressources) {
            ressource.close();
        }
        Optional.ofNullable(adaptateur).ifPresent(EcouteurMllpAdaptateur::stop);
    }

    /** Port occupé par un autre socket jusqu'à la fin du test. */
    private int portOccupe() throws IOException {
        ServerSocket occupe = new ServerSocket(0);
        ressources.add(occupe);
        return occupe.getLocalPort();
    }

    /** Client fermé après le test : aucun try dans les tests (AAA). */
    private ClientMllp connecter(int port) {
        ClientMllp client = ClientMllp.ouvrir(port);
        ressources.add(client);
        return client;
    }

    private ClientMllp connecterTls(int port, SSLContext contexte) throws IOException {
        ClientMllp client = ClientMllp.ouvrirTls(port, contexte);
        ressources.add(client);
        return client;
    }

    private int demarrer(ProprietesMllp proprietes) {
        adaptateur = new EcouteurMllpAdaptateur(proprietes, new DependancesMllp(banc.reception(), mesures, UUID::randomUUID,
                ReceptionTransportBanc.horloge()));
        adaptateur.start();
        return adaptateur.ecouteurs(new LocataireId(proprietes.ecouteurs().getFirst().locataire())).getFirst().port();
    }

    private int demarrer(ProprietesMllp.Ecouteur ecouteur) {
        return demarrer(new ProprietesMllp(List.of(ecouteur), DataSize.ofBytes(1500), Duration.ofSeconds(5), 2, Duration.ofSeconds(2), null));
    }

    private int demarrerEnClair() {
        banc.connecteur(locataire, CONNECTEUR);
        return demarrer(new ProprietesMllp.Ecouteur(0, locataire.valeur(), CONNECTEUR, CLAIR, BOUCLE, null));
    }

    private ProprietesMllp.Tls tls(boolean mutuel) {
        return new ProprietesMllp.Tls(true, magasins.serveur().toString(), MagasinsTls.MOT_DE_PASSE, mutuel,
                magasins.confianceServeur().toString(), MagasinsTls.MOT_DE_PASSE);
    }

    @Test
    void doitAccuserAAUnA01EtLAppliquerDansLeTenantDeLEcouteur() throws IOException {
        // Arrange
        int port = demarrerEnClair();
        ClientMllp client = connecter(port);
        client.envoyer(Hl7Fabrique.adt("A01", "MSG-0001").texte());

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("\rMSA|AA|MSG-0001|");
        assertThat(banc.messages(locataire)).singleElement().satisfies(message -> assertThat(message.reception().controle())
                .isEqualTo("MSG-0001"));
    }

    @Test
    void doitAccuserDansLOrdreTroisMessagesDontUnFragmente() throws IOException {
        // Arrange
        int port = demarrerEnClair();
        ClientMllp client = connecter(port);
        client.envoyer(Hl7Fabrique.adt("A01", "M-1").texte());
        client.envoyerEnDeux(Hl7Fabrique.adt("A02", "M-2").texte());
        client.envoyer(Hl7Fabrique.adt("A03", "M-3").texte());

        // Act
        List<String> accuses = List.of(client.accuse(), client.accuse(), client.accuse());

        // Assert
        assertThat(accuses).extracting(accuse -> accuse.substring(accuse.indexOf("MSA|"))).containsExactly("MSA|AA|M-1|", "MSA|AA|M-2|",
                "MSA|AA|M-3|");
    }

    @Test
    void doitRejeterUnTexteQuiNEstPasUnMessageSansRienJournaliser() throws IOException {
        // Arrange
        int port = demarrerEnClair();
        ClientMllp client = connecter(port);
        client.envoyer("Bonjour, ceci n'est pas un message HL7");

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("MSA|AR||integration.message.illisible");
        assertThat(banc.messages(locataire)).isEmpty();
    }

    @Test
    void doitRejeterUneTrameTropVolumineuseEtFermerLaConnexion() throws IOException {
        // Arrange
        int port = demarrerEnClair();
        ClientMllp client = connecter(port);
        client.envoyer(Hl7Fabrique.adt("A01", "M-GROS").entete() + "\rNTE|" + "X".repeat(4000));

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("MSA|AR|M-GROS|integration.message.trop-volumineux");
        assertThat(client.estFermeeParLeServeur()).isTrue();
    }

    @Test
    void doitRejeterSurUneErreurTechniqueSansRienAppliquer() throws IOException {
        // Arrange
        int port = demarrerEnClair();
        banc.voisins().refuserLeParcours(() -> new IllegalStateException("base indisponible"));
        ClientMllp client = connecter(port);
        client.envoyer(Hl7Fabrique.adt("A01", "M-PANNE").texte());

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("MSA|AR|M-PANNE|integration.erreur-technique");
    }

    @Test
    void doitFermerSansAccuseUneConnexionDUneAdresseNonAutorisee() throws IOException {
        // Arrange
        banc.connecteur(locataire, CONNECTEUR);
        int port = demarrer(new ProprietesMllp.Ecouteur(0, locataire.valeur(), CONNECTEUR, CLAIR, List.of("10.0.0.0/8"), null));
        ClientMllp client = connecter(port);

        // Act
        boolean estFermee = client.estFermeeParLeServeur();

        // Assert
        assertThat(estFermee).isTrue();
    }

    @Test
    void doitRefuserUneConnexionAuDelaDuPlafond() throws IOException {
        // Arrange
        int port = demarrerEnClair();
        ClientMllp premiere = connecter(port);
        ClientMllp deuxieme = connecter(port);
        premiere.envoyer(Hl7Fabrique.adt("A01", "P-1").texte());
        deuxieme.envoyer(Hl7Fabrique.adt("A01", "P-2").texte());
        premiere.accuse();
        deuxieme.accuse();
        ClientMllp troisieme = connecter(port);

        // Act
        boolean estFermee = troisieme.estFermeeParLeServeur();

        // Assert
        assertThat(estFermee).isTrue();
    }

    @Test
    void doitFermerUneConnexionInactive() throws IOException {
        // Arrange
        banc.connecteur(locataire, CONNECTEUR);
        int port = demarrer(new ProprietesMllp(List.of(new ProprietesMllp.Ecouteur(0, locataire.valeur(), CONNECTEUR, CLAIR, BOUCLE, null)),
                null, Duration.ofMillis(200), null, null, null));
        ClientMllp client = connecter(port);

        // Act
        boolean estFermee = client.estFermeeParLeServeur();

        // Assert
        assertThat(estFermee).isTrue();
    }

    @Test
    void doitAppliquerAuSeulTenantDeLEcouteurMalgreUnConnecteurDeMemeCodeAilleurs() throws IOException {
        // Arrange
        LocataireId autre = new LocataireId(UUID.randomUUID());
        banc.connecteur(locataire, CONNECTEUR);
        banc.connecteur(autre, CONNECTEUR);
        demarrer(ProprietesMllp.de(List.of(new ProprietesMllp.Ecouteur(0, locataire.valeur(), CONNECTEUR, CLAIR, BOUCLE, null),
                new ProprietesMllp.Ecouteur(0, autre.valeur(), CONNECTEUR, CLAIR, BOUCLE, null))));
        int portAutre = adaptateur.ecouteurs(autre).getFirst().port();
        ClientMllp client = connecter(portAutre);
        client.envoyer(Hl7Fabrique.adt("A01", "M-T").texte().replace("|VinaMedic|SQO|", "|VinaMedic|" + locataire.valeur() + "|"));

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("MSA|AA|M-T|");
        assertThat(banc.messages(autre)).hasSize(1);
        assertThat(banc.messages(locataire)).isEmpty();
    }

    @Test
    void doitAccepterUnClientMuniDuCertificatEnTlsMutuel() throws Exception {
        // Arrange
        banc.connecteur(locataire, CONNECTEUR);
        int port = demarrer(new ProprietesMllp.Ecouteur(0, locataire.valeur(), CONNECTEUR, tls(true), List.of(), null));
        ClientMllp client = connecterTls(port, magasins.contexteClient(true));
        client.envoyer(Hl7Fabrique.adt("A01", "M-TLS").texte());

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("MSA|AA|M-TLS|");
    }

    @Test
    void doitAccepterEnTlsSimpleUnClientSansCertificat() throws Exception {
        // Arrange
        banc.connecteur(locataire, CONNECTEUR);
        int port = demarrer(new ProprietesMllp.Ecouteur(0, locataire.valeur(), CONNECTEUR, tls(false), List.of(), null));
        ClientMllp client = connecterTls(port, magasins.contexteClient(false));
        client.envoyer(Hl7Fabrique.adt("A01", "M-TLS-SIMPLE").texte());

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("MSA|AA|M-TLS-SIMPLE|");
        assertThat(adaptateur.ecouteurs(locataire).getFirst()).satisfies(vue -> {
            assertThat(vue.estChiffre()).isTrue();
            assertThat(vue.estMutuel()).isFalse();
        });
    }

    @Test
    void doitTerminerLeMessageEnCoursAvantDeFermerALArret() {
        // Arrange
        int port = demarrerEnClair();
        CountDownLatch enTraitement = new CountDownLatch(1);
        CountDownLatch liberation = new CountDownLatch(1);
        banc.voisins().refuserLeParcours(() -> attendreLiberation(enTraitement, liberation));
        ClientMllp client = connecter(port);
        client.envoyer(Hl7Fabrique.adt("A01", "M-EN-COURS").texte());
        Thread arret = Thread.ofVirtual().start(() -> arreterPendantLeTraitement(enTraitement, liberation));
        ressources.add(arret::join);

        // Act
        String accuse = client.accuse();

        // Assert
        assertThat(accuse).contains("MSA|AR|M-EN-COURS|integration.erreur-technique");
        assertThat(client.estFermeeParLeServeur()).isTrue();
    }

    /** Le traitement signale qu'il a commencé, puis attend d'être libéré : l'arrêt survient pendant le message (règle 9). */
    private static RuntimeException attendreLiberation(CountDownLatch enTraitement, CountDownLatch liberation) {
        enTraitement.countDown();
        attendre(liberation);
        return new IllegalStateException("traitement interrompu par l'arrêt");
    }

    /** Une fois le message en traitement, l'arrêt est lancé puis le traitement libéré ; quel que soit l'ordre, l'accusé part avant la fermeture. */
    private void arreterPendantLeTraitement(CountDownLatch enTraitement, CountDownLatch liberation) {
        attendre(enTraitement);
        Thread arret = Thread.ofVirtual().start(adaptateur::stop);
        liberation.countDown();
        ressources.add(arret::join);
    }

    private static void attendre(CountDownLatch barriere) {
        try {
            assertThat(barriere.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void doitRefuserAvantToutEchangeUnClientSansCertificatEnTlsMutuel() throws Exception {
        // Arrange
        banc.connecteur(locataire, CONNECTEUR);
        int port = demarrer(new ProprietesMllp.Ecouteur(0, locataire.valeur(), CONNECTEUR, tls(true), List.of(), null));
        SSLContext sansCertificat = magasins.contexteClient(false);

        // Act
        boolean recuUnAccuse = ClientMllp.recoitUnAccuse(port, sansCertificat, Hl7Fabrique.adt("A01", "M-REFUS").texte());

        // Assert
        assertThat(recuUnAccuse).isFalse();
        assertThat(banc.messages(locataire)).isEmpty();
    }

    @Test
    void doitExposerLEtatDeLEcouteurAuSeulTenantConcerne() throws IOException {
        // Arrange
        int port = demarrerEnClair();
        ClientMllp client = connecter(port);
        client.envoyer(Hl7Fabrique.adt("A01", "M-ETAT").texte());
        client.accuse();

        // Act
        List<EcouteurVue> ecouteurs = adaptateur.ecouteurs(locataire);

        // Assert
        assertThat(ecouteurs).containsExactly(new EcouteurVue(CONNECTEUR, port, false, false, true, 1,
                Optional.of(ReceptionTransportBanc.MAINTENANT)));
        assertThat(adaptateur.ecouteurs(new LocataireId(UUID.randomUUID()))).isEmpty();
        assertThat(mesures.get("vinamedic.mllp.messages").tag("accuse", "AA").counter().count()).isEqualTo(1.0);
    }

    @Test
    void doitFermerLesConnexionsAuRepasALArret() throws IOException {
        // Arrange
        int port = demarrerEnClair();
        ClientMllp client = connecter(port);
        client.envoyer(Hl7Fabrique.adt("A01", "M-ARRET").texte());
        client.accuse();

        // Act
        adaptateur.stop();

        // Assert
        assertThat(client.estFermeeParLeServeur()).isTrue();
        assertThat(adaptateur.isRunning()).isFalse();
    }

    @Test
    void neDoitRienOuvrirSansEcouteurDeclare() {
        // Arrange
        adaptateur = new EcouteurMllpAdaptateur(ProprietesMllp.de(null), new DependancesMllp(banc.reception(),
                mesures, UUID::randomUUID, ReceptionTransportBanc.horloge()));

        // Act
        adaptateur.start();

        // Assert
        assertThat(adaptateur.isRunning()).isFalse();
    }

    @Test
    void doitEmpecherLeDemarrageSurUnPortDejaPris() throws IOException {
        // Arrange
        ProprietesMllp.Ecouteur ecouteur = new ProprietesMllp.Ecouteur(portOccupe(), locataire.valeur(), CONNECTEUR, CLAIR, BOUCLE, null);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> demarrer(ecouteur)).withMessageContaining("indisponible");
    }

    @Test
    void doitEmpecherLeDemarrageAvecUnMagasinIllisible() {
        // Arrange
        ProprietesMllp.Ecouteur ecouteur = new ProprietesMllp.Ecouteur(0, locataire.valeur(), CONNECTEUR,
                new ProprietesMllp.Tls(true, "/introuvable/serveur.p12", "x", false, null, null), List.of(), null);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> demarrer(ecouteur)).withMessageContaining("magasin TLS illisible");
    }
}
