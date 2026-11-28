package ca.vinaitsolution.vinamedic.integration.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.JournalMessagesGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.evenement.MessageEnException;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.PatientNonRapproche;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ReceptionOccupee;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AnalyseurHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationFabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.RasFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Réservation de la trace MSH-10 sous concurrence réelle (VM-04b, PostgreSQL) : une trace devenue définitive entre les deux unités
 * de travail d'une réception refusée n'est jamais remplacée (C1) ; une réception qui attend trop le verrou d'une concurrente est
 * refusée pour un temps, sans trace ni quarantaine (R1) ; aucun des deux cas n'annonce de message en exception, et l'attente bornée
 * de la réservation ne s'étend pas aux écritures suivantes de l'unité de travail. Les fils sont ordonnés par loquets ; seule
 * l'observation d'une attente de verrou interroge {@code pg_stat_activity} à intervalles courts.
 */
class ReservationConcurrenteTest extends IntegrationPostgres {

    @Autowired
    private ConnecteurRepository connecteurs;

    @Autowired
    private MessageRepository messages;

    @Autowired
    private QuarantaineRepository quarantaine;

    @Autowired
    private JournalMessagesGestionnaire.Outils outils;

    @Autowired
    private EntityManager entites;

    @Autowired
    private UniteDeTravail uniteDeTravail;

    @Autowired
    private TraitementMessageGestionnaire traitement;

    @Autowired
    private TransactionTemplate transaction;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ExecutorService fils = Executors.newSingleThreadExecutor();
    private final CountDownLatch liberer = new CountDownLatch(1);
    private final List<MessageEnException> annonces = new CopyOnWriteArrayList<>();
    private JournalMessagesGestionnaire journal;

    /** Journal réel, dont la publication est observée : chaque annonce {@link MessageEnException}, de l'un ou l'autre fil. */
    private JournalMessagesGestionnaire journal() {
        if (journal == null) {
            journal = new JournalMessagesGestionnaire(messages, quarantaine, new JournalMessagesGestionnaire.Outils(outils.generateur(),
                    outils.horloge(), this::publier));
        }
        return journal;
    }

    /** Réception réelle (traitements et unité de travail du contexte) sur le journal observé. */
    private RecevoirMessageGestionnaire reception() {
        return new RecevoirMessageGestionnaire(connecteurs, journal(), traitement, uniteDeTravail);
    }

    private void publier(EvenementDomaine evenement) {
        if (evenement instanceof MessageEnException annonce) {
            annonces.add(annonce);
        }
        outils.publicateur().publier(evenement);
    }

    /** Libère les fils encore en attente, même après un échec d'assertion : aucun essai ne laisse un verrou ou un fil derrière lui. */
    @AfterEach
    void liberer() throws InterruptedException {
        liberer.countDown();
        fils.shutdown();
        fils.awaitTermination(60, TimeUnit.SECONDS);
    }

    private Connecteur connecteur() {
        Connecteur connecteur = IntegrationFabrique.connecteur(locataire, "GX-" + UUID.randomUUID().toString().substring(0, 8)
                .toUpperCase(), UUID.randomUUID());
        connecteurs.ajouter(connecteur);
        return connecteur;
    }

    private long compter(String table) {
        return proprietaire().sql("SELECT count(*) FROM " + table + " WHERE locataire_id = :l").param("l", locataire.valeur())
                .query(Long.class).single();
    }

    private String statut(String controle) {
        return proprietaire().sql("SELECT statut FROM integration.message WHERE locataire_id = :l AND controle = :c")
                .param("l", locataire.valeur()).param("c", controle).query(String.class).single();
    }

    /**
     * Réception dont le premier traitement (fil A) lance une seconde réception du même message (fil B) puis refuse ; la seconde
     * unité de travail de A n'est ouverte qu'une fois B validé : B est passé entre les deux unités de A.
     */
    private final class ScenarioC1 {

        private final AtomicInteger traitements = new AtomicInteger();
        private final CompletableFuture<Future<ReceptionVue>> seconde = new CompletableFuture<>();
        private final ThreadLocal<Integer> unites = ThreadLocal.withInitial(() -> 0);
        private final RecevoirMessageGestionnaire gestionnaire;
        private final RecevoirMessageCommande commande;

        private ScenarioC1(Connecteur connecteur, String contenu) {
            this.commande = new RecevoirMessageCommande(locataire, connecteur.definition().code().valeur(), contenu);
            this.gestionnaire = new RecevoirMessageGestionnaire(connecteurs, journal(), new TraitementMessageGestionnaire(null, null,
                    null) {
                @Override
                public StatutMessage appliquer(Connecteur cible, MessageHl7 message) {
                    if (traitements.incrementAndGet() == 1) {
                        seconde.complete(fils.submit(() -> ScenarioC1.this.gestionnaire.traiter(commande)));
                        throw new PatientNonRapproche();
                    }
                    return StatutMessage.TRAITE;
                }
            }, new UniteDeTravail() {
                @Override
                public <T> T executer(Supplier<T> traitement) {
                    unites.set(unites.get() + 1);
                    if (unites.get() == 2 && seconde.isDone()) {
                        attendre(seconde.join());
                    }
                    return uniteDeTravail.executer(traitement);
                }
            });
        }

        private static void attendre(Future<ReceptionVue> fin) {
            try {
                fin.get(60, TimeUnit.SECONDS);
            } catch (Exception interrompu) {
                throw new IllegalStateException(interrompu);
            }
        }
    }

    @Test
    void doitRendreUnDoublonQuandLaTraceEstDevenueDefinitiveEntreLesDeuxUnitesDeTravail() throws Exception {
        // Arrange
        ScenarioC1 scenario = new ScenarioC1(connecteur(), RasFabrique.ras("C1-1").texte());

        // Act
        ReceptionVue premiere = scenario.gestionnaire.traiter(scenario.commande);

        // Assert
        assertThat(premiere).isEqualTo(new ReceptionVue("TRAITE", Optional.empty(), true));
        assertThat(scenario.seconde.join().get(60, TimeUnit.SECONDS)).isEqualTo(new ReceptionVue("TRAITE", Optional.empty(),
                false));
        assertThat(statut("C1-1")).isEqualTo("TRAITE");
        assertThat(compter("integration.quarantaine")).isZero();
        assertThat(annonces).isEmpty();
    }

    @Test
    void doitRefuserPourUnTempsUneReceptionQuiAttendTropLeVerrouDUneConcurrente() throws Exception {
        // Arrange
        Connecteur connecteur = connecteur();
        String contenu = RasFabrique.ras("R1-1").texte();
        MessageHl7 message = AnalyseurHl7.analyser(contenu);
        CountDownLatch reservee = new CountDownLatch(1);
        fils.submit(() -> transaction.executeWithoutResult(statut -> {
            journal().reserver(connecteur, message);
            reservee.countDown();
            await(liberer);
            statut.setRollbackOnly();
        }));
        reservee.await(60, TimeUnit.SECONDS);

        // Act
        Throwable refus = catchThrowable(() -> reception().traiter(new RecevoirMessageCommande(locataire,
                connecteur.definition().code().valeur(), contenu)));

        // Assert
        assertThat(refus).isInstanceOf(ReceptionOccupee.class).hasMessage(ReceptionOccupee.CODE);
        assertThat(((ReceptionOccupee) refus).secondesAvantReprise()).isEqualTo(2);
        assertThat(compter("integration.message")).isZero();
        assertThat(compter("integration.quarantaine")).isZero();
        assertThat(annonces).isEmpty();
    }

    @Test
    void doitLaisserAuxEcrituresSuivantesDeLUniteDeTravailLeurPropreAttenteDeVerrou() throws Exception {
        // Arrange
        Connecteur connecteur = connecteur();
        MessageHl7 message = AnalyseurHl7.analyser(RasFabrique.ras("R1-2").texte());
        Connection detenteur = verrouiller(connecteur);
        Future<Boolean> attenteObservee = fils.submit(() -> libererApresUneAttenteDe(detenteur));

        // Act
        Throwable echec = catchThrowable(() -> transaction.executeWithoutResult(statut -> {
            journal().reserver(connecteur, message);
            entites.createNativeQuery("UPDATE integration.connecteur SET nom = nom WHERE locataire_id = :l AND id = :i")
                    .setParameter("l", locataire.valeur()).setParameter("i", connecteur.id().valeur()).executeUpdate();
            statut.setRollbackOnly();
        }));

        // Assert
        assertThat(echec).isNull();
        assertThat(attenteObservee.get(60, TimeUnit.SECONDS)).isTrue();
    }

    /**
     * Verrou tenu par une autre session sur la ligne du connecteur, jusqu'à la libération : {@code FOR NO KEY UPDATE} laisse passer
     * le contrôle de clé étrangère de la réservation ({@code FOR KEY SHARE}) et n'arrête que la mise à jour qui suit.
     */
    private static Connection verrouiller(Connecteur connecteur) throws SQLException {
        Connection detenteur = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        detenteur.setAutoCommit(false);
        try (PreparedStatement verrou = detenteur.prepareStatement(
                "SELECT 1 FROM integration.connecteur WHERE id = ? FOR NO KEY UPDATE")) {
            verrou.setObject(1, connecteur.id().valeur());
            verrou.executeQuery().close();
        }
        return detenteur;
    }

    /**
     * Libère le verrou une fois l'écriture concurrente vue en attente depuis plus de 2,5 s (au-delà de l'attente bornée de la
     * réservation) ; rend {@code false} si elle n'a jamais attendu si longtemps (coupée par un {@code lock_timeout} resté posé).
     */
    private static boolean libererApresUneAttenteDe(Connection detenteur) throws SQLException {
        boolean observee = false;
        for (int essai = 0; essai < 400 && !observee; essai++) {
            observee = proprietaire().sql("SELECT count(*) > 0 FROM (SELECT pg_sleep(0.05)) AS pause, pg_stat_activity "
                    + "WHERE wait_event_type = 'Lock' AND query LIKE 'UPDATE integration.connecteur%' "
                    + "AND clock_timestamp() - query_start > interval '2500 milliseconds'").query(Boolean.class).single();
        }
        detenteur.commit();
        detenteur.close();
        return observee;
    }

    private static void await(CountDownLatch loquet) {
        try {
            loquet.await(60, TimeUnit.SECONDS);
        } catch (InterruptedException interrompu) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrompu);
        }
    }
}
