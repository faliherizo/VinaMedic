package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.EvaluerUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.vue.UsagerADepisterVue;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.IntStream;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static ca.vinaitsolution.vinamedic.decision.infrastructure.DonneesCliniquesEssai.AUJOURDHUI;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Idempotence sous concurrence réelle (ADR 0048) : deux évaluations simultanées du même usager — deux événements reçus ensemble —
 * ne créent qu'une alerte ; le verrou consultatif de la clé sérialise, l'index unique partiel reste le second rideau. Deux
 * instances qui réservent la boîte du dépistage au même instant se partagent ses usagers sans doublon ({@code SKIP LOCKED}).
 */
class ConcurrenceDecisionTest extends IntegrationPostgres {

    @Autowired
    private EvaluerUsagerGestionnaire evaluation;

    @Autowired
    private RegleRepository regles;

    @Autowired
    private PlatformTransactionManager transactions;

    @Autowired
    private BoiteDepistage boite;

    private List<UsagerADepisterVue> reservationsSimultanees(LocataireId locataire, Instant maintenant) throws Exception {
        CyclicBarrier depart = new CyclicBarrier(2);
        Callable<List<UsagerADepisterVue>> reservation = () -> {
            depart.await(10, TimeUnit.SECONDS);
            return boite.reserver(locataire, new BoiteDepistage.Reservation(maintenant, Duration.ofMinutes(2), 15, 5));
        };
        ExecutorService fils = Executors.newFixedThreadPool(2);
        try {
            List<Future<List<UsagerADepisterVue>>> issues = fils.invokeAll(List.of(reservation, reservation));
            return java.util.stream.Stream.concat(issues.get(0).get().stream(), issues.get(1).get().stream()).toList();
        } finally {
            fils.shutdownNow();
        }
    }

    private Callable<Boolean> evaluer(CyclicBarrier depart, EvaluerUsagerCommande commande) {
        TransactionTemplate transaction = new TransactionTemplate(transactions);
        return () -> {
            depart.await(10, TimeUnit.SECONDS);
            transaction.executeWithoutResult(etat -> evaluation.traiter(commande));
            return true;
        };
    }

    private List<Boolean> simultanement(EvaluerUsagerCommande commande) throws Exception {
        CyclicBarrier depart = new CyclicBarrier(2);
        ExecutorService fils = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> issues = fils.invokeAll(List.of(evaluer(depart, commande), evaluer(depart, commande)));
            return List.of(issues.get(0).get(), issues.get(1).get());
        } finally {
            fils.shutdownNow();
        }
    }

    @Test
    void doitNeCreerQuUneAlertePourDeuxEvaluationsSimultaneesDuMemeUsager() throws Exception {
        // Arrange
        UUID tenant = UUID.randomUUID();
        UUID patient = UUID.randomUUID();
        Jetons.inscrire(tenant);
        DonneesCliniquesEssai donnees = new DonneesCliniquesEssai(tenant);
        donnees.echelle();
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), null);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI);
        regles.ajouter(DecisionFabrique.approuvee(new LocataireId(tenant), "DUREE", DecisionFabrique.dureeMax(7,
                DecisionFabrique.AUJOURDHUI)));

        // Act
        List<Boolean> issues = simultanement(new EvaluerUsagerCommande(new LocataireId(tenant), new PatientRef(patient)));

        // Assert
        assertThat(issues).containsExactly(true, true);
        assertThat(proprietaire().sql("SELECT count(*) FROM decision.alerte WHERE locataire_id = :t").param("t", tenant)
                .query(Long.class).single()).isEqualTo(1L);
    }

    @Test
    void doitPartagerLaBoiteEntreDeuxReservationsSimultaneesSansDoublon() throws Exception {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Instant maintenant = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.MILLIS);
        IntStream.range(0, 20).forEach(rang -> boite.inscrire(locataire, new PatientRef(UUID.randomUUID()), AUJOURDHUI, maintenant));

        // Act
        List<UsagerADepisterVue> reserves = reservationsSimultanees(locataire, maintenant);

        // Assert
        assertThat(reserves).hasSize(20).extracting(UsagerADepisterVue::patient).doesNotHaveDuplicates();
    }
}
