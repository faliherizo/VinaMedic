package ca.vinaitsolution.vinamedic.integration.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.application.commande.RecevoirMessageCommande;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.JournalMessagesGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.RecevoirMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.TraitementMessageGestionnaire;
import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.integration.application.vue.ReceptionVue;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.PatientNonRapproche;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ReceptionOccupee;
import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AnalyseurHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationFabrique;
import ca.vinaitsolution.vinamedic.integration.doublure.RasFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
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
 * refusée pour un temps, sans trace ni quarantaine (R1). Les fils sont ordonnés par loquets, jamais par des pauses.
 */
class ReservationConcurrenteTest extends IntegrationPostgres {

    @Autowired
    private ConnecteurRepository connecteurs;

    @Autowired
    private JournalMessagesGestionnaire journal;

    @Autowired
    private UniteDeTravail uniteDeTravail;

    @Autowired
    private RecevoirMessageGestionnaire reception;

    @Autowired
    private TransactionTemplate transaction;

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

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

        private final ExecutorService fils = Executors.newSingleThreadExecutor();
        private final AtomicInteger traitements = new AtomicInteger();
        private final CompletableFuture<Future<ReceptionVue>> seconde = new CompletableFuture<>();
        private final ThreadLocal<Integer> unites = ThreadLocal.withInitial(() -> 0);
        private final RecevoirMessageGestionnaire gestionnaire;
        private final RecevoirMessageCommande commande;

        private ScenarioC1(Connecteur connecteur, String contenu) {
            this.commande = new RecevoirMessageCommande(locataire, connecteur.definition().code().valeur(), contenu);
            this.gestionnaire = new RecevoirMessageGestionnaire(connecteurs, journal, new TraitementMessageGestionnaire(null, null,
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
        assertThat(premiere).isEqualTo(new ReceptionVue("TRAITE", java.util.Optional.empty(), true));
        assertThat(scenario.seconde.join().get(60, TimeUnit.SECONDS)).isEqualTo(new ReceptionVue("TRAITE", java.util.Optional.empty(),
                false));
        assertThat(statut("C1-1")).isEqualTo("TRAITE");
        assertThat(compter("integration.quarantaine")).isZero();
        scenario.fils.shutdown();
    }

    @Test
    void doitRefuserPourUnTempsUneReceptionQuiAttendTropLeVerrouDUneConcurrente() throws Exception {
        // Arrange
        Connecteur connecteur = connecteur();
        String contenu = RasFabrique.ras("R1-1").texte();
        MessageHl7 message = AnalyseurHl7.analyser(contenu);
        CountDownLatch reservee = new CountDownLatch(1);
        CountDownLatch liberer = new CountDownLatch(1);
        ExecutorService fils = Executors.newSingleThreadExecutor();
        Future<?> concurrente = fils.submit(() -> transaction.executeWithoutResult(statut -> {
            journal.reserver(connecteur, message);
            reservee.countDown();
            await(liberer);
            statut.setRollbackOnly();
        }));
        reservee.await(60, TimeUnit.SECONDS);

        // Act
        Throwable refus = catchThrowable(() -> reception.traiter(new RecevoirMessageCommande(locataire,
                connecteur.definition().code().valeur(), contenu)));

        // Assert
        liberer.countDown();
        concurrente.get(60, TimeUnit.SECONDS);
        fils.shutdown();
        assertThat(refus).isInstanceOf(ReceptionOccupee.class).hasMessage(ReceptionOccupee.CODE);
        assertThat(((ReceptionOccupee) refus).secondesAvantReprise()).isEqualTo(2);
        assertThat(compter("integration.message")).isZero();
        assertThat(compter("integration.quarantaine")).isZero();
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
