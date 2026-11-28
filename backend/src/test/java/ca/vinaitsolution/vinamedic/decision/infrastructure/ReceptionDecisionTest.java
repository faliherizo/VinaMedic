package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.AlertesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.ConsommationBoiteAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.PassageQuotidienAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.evenement.AntibiogrammeRecu;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement.AdministrationEnregistree;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.infrastructure.DonneesCliniquesEssai.AUJOURDHUI;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dépistage sur événement de bout en bout sur PostgreSQL réel (S1, ADR 0048) : une administration (VM-04) ou un antibiogramme
 * (VM-05) inscrit l'usager à la boîte dans la transaction de la réception, sans l'évaluer ; la consommation de la boîte l'évalue
 * dans sa transaction et le retire ; une réception annulée n'inscrit rien ; un événement rejoué ne duplique rien ; une évaluation
 * en échec garde l'usager, dépisté au passage suivant ; une réception pendant le dépistage n'est jamais perdue ; une molécule
 * retirée de la surveillance n'alerte plus (EF-24) ; le passage quotidien réinscrit l'usager suivi.
 */
class ReceptionDecisionTest extends IntegrationPostgres {

    private final UUID tenant = UUID.randomUUID();
    private final LocataireId locataire = new LocataireId(tenant);
    private final UUID patient = UUID.randomUUID();
    private final DonneesCliniquesEssai donnees = new DonneesCliniquesEssai(tenant);

    @Autowired
    private ApplicationEventPublisher publicateur;

    @Autowired
    private PlatformTransactionManager transactions;

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository depotAlertes;

    @Autowired
    private AlertesUsagers alertes;

    @Autowired
    private BoiteDepistage boite;

    @Autowired
    private EvaluerUsagerGestionnaire.Depistage depistage;

    @Autowired
    private EvaluerUsagerGestionnaire.Services services;

    @Autowired
    private ConsommationBoiteAdaptateur.Moyens moyens;

    @Autowired
    private PassageQuotidienAdaptateur passage;

    @BeforeEach
    void preparer() {
        Jetons.inscrire(tenant);
        donnees.echelle();
        regles.ajouter(DecisionFabrique.approuvee(locataire, "DUREE-CARBA", new ContenuRegle(TypeCritere.DUREE_DEPASSEE,
                new Parametres(Map.of("dureeMaxJours", "7", "classesAtc", "J01DH")), "URGENTE", DecisionFabrique.AUJOURDHUI,
                SUGGESTION, 7, true)));
    }

    /** Dépôt des règles dont la première lecture échoue (base indisponible le temps d'un passage), puis délègue au dépôt réel. */
    private RegleRepository enPanneUneFois() {
        AtomicBoolean enPanne = new AtomicBoolean(true);
        return (RegleRepository) Proxy.newProxyInstance(RegleRepository.class.getClassLoader(), new Class<?>[] {RegleRepository.class},
                (instance, methode, arguments) -> {
                    if (enPanne.getAndSet(false)) {
                        throw new IllegalStateException("indisponible");
                    }
                    try {
                        return methode.invoke(regles, arguments);
                    } catch (InvocationTargetException cause) {
                        throw cause.getCause();
                    }
                });
    }

    /** Consommation de la boîte limitée au tenant de l'essai, nouvel essai immédiat après un échec. */
    private ConsommationBoiteAdaptateur consommation(RegleRepository depot) {
        return new ConsommationBoiteAdaptateur((Pagination pagination) -> new Page<>(List.of(tenant.toString()), 1, 1, 1),
                new EvaluerUsagerGestionnaire(depot, depotAlertes, depistage, services), boite,
                new ConsommationBoiteAdaptateur.Moyens(moyens.transaction(), moyens.horloge(), moyens.mesures(),
                        new ProprietesDecision.Boite(true, null, 100, 5, Duration.ZERO, null)));
    }

    private void consommer() {
        consommation(regles).consommer();
    }

    private AdministrationEnregistree administration() {
        return new AdministrationEnregistree(locataire, UUID.randomUUID(), patient, Optional.empty(), "MERO", "IV", AUJOURDHUI,
                "AJOUT");
    }

    private void publierDansUneTransaction(Object evenement, boolean annulee) {
        new TransactionTemplate(transactions).executeWithoutResult(etat -> {
            publicateur.publishEvent(evenement);
            if (annulee) {
                etat.setRollbackOnly();
            }
        });
    }

    private List<AlertePublieeVue> ouvertes() {
        return alertes.ouvertes(locataire, patient.toString(), new Pagination(1, 20)).elements();
    }

    private void meroDepuis(int jours) {
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), null);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(jours), AUJOURDHUI);
    }

    /** Une réception du même usager pendant son dépistage (départ simultané), puis le passage suivant de la boîte. */
    private void receptionPendantLeDepistagePuisPassageSuivant() throws Exception {
        CyclicBarrier depart = new CyclicBarrier(2);
        ExecutorService fils = Executors.newFixedThreadPool(2);
        try {
            Callable<Boolean> depistageEnCours = () -> {
                depart.await(10, TimeUnit.SECONDS);
                consommer();
                return true;
            };
            Callable<Boolean> reception = () -> {
                depart.await(10, TimeUnit.SECONDS);
                publierDansUneTransaction(administration(), false);
                return true;
            };
            fils.invokeAll(List.of(depistageEnCours, reception)).forEach(issue -> assertThat(issue).succeedsWithin(Duration.ofSeconds(30)));
        } finally {
            fils.shutdownNow();
        }
        consommer();
    }

    @Test
    void doitInscrireLUsagerDansLaTransactionDeLaReceptionSansLEvaluer() {
        // Arrange
        meroDepuis(9);

        // Act
        publierDansUneTransaction(administration(), false);

        // Assert
        assertThat(boite.profondeur(locataire)).isEqualTo(1);
        assertThat(ouvertes()).isEmpty();
    }

    @Test
    void doitEmettreUneAlerteALaConsommationDeLaBoiteEtRetirerLUsager() {
        // Arrange
        meroDepuis(9);
        publierDansUneTransaction(administration(), false);

        // Act
        consommer();

        // Assert
        assertThat(ouvertes()).singleElement().satisfies(alerte -> {
            assertThat(alerte.motifArguments()).containsEntry("molecule", "MERO").containsEntry("jours", "10");
            assertThat(alerte.prioriteRang()).isEqualTo(1);
            assertThat(alerte.etat()).isEqualTo("NOUVELLE");
        });
        assertThat(boite.profondeur(locataire)).isZero();
    }

    @Test
    void doitNeRienInscrireQuandLaTransactionDeLaReceptionEstAnnulee() {
        // Arrange
        meroDepuis(9);
        publierDansUneTransaction(administration(), true);

        // Act
        consommer();

        // Assert
        assertThat(boite.profondeur(locataire)).isZero();
        assertThat(ouvertes()).isEmpty();
    }

    @Test
    void doitNePasDupliquerLAlertePourUnEvenementRejoue() {
        // Arrange
        meroDepuis(9);
        publierDansUneTransaction(administration(), false);
        consommer();
        publierDansUneTransaction(administration(), false);

        // Act
        consommer();

        // Assert
        assertThat(ouvertes()).hasSize(1);
    }

    @Test
    void doitGarderEtCompterUnUsagerDontLEvaluationEchoue() {
        // Arrange
        meroDepuis(9);
        publierDansUneTransaction(administration(), false);

        // Act
        consommation(enPanneUneFois()).consommer();

        // Assert
        assertThat(ouvertes()).isEmpty();
        assertThat(proprietaire().sql("SELECT essais, derniere_erreur FROM decision.usager_a_depister WHERE locataire_id = :t")
                .param("t", tenant).query((ligne, rang) -> ligne.getInt(1) + " " + ligne.getString(2)).single())
                .isEqualTo("1 IllegalStateException");
    }

    @Test
    void doitDepisterAuPassageSuivantUnUsagerDontLEvaluationAEchoue() {
        // Arrange
        meroDepuis(9);
        publierDansUneTransaction(administration(), false);
        consommation(enPanneUneFois()).consommer();

        // Act
        consommer();

        // Assert
        assertThat(ouvertes()).hasSize(1);
        assertThat(boite.profondeur(locataire)).isZero();
    }

    @Test
    void doitNePerdreAucuneReceptionSurvenuePendantLeDepistage() throws Exception {
        // Arrange
        meroDepuis(9);
        publierDansUneTransaction(administration(), false);

        // Act
        receptionPendantLeDepistagePuisPassageSuivant();

        // Assert
        assertThat(ouvertes()).hasSize(1);
        assertThat(boite.profondeur(locataire)).isZero();
    }

    @Test
    void doitCesserDAlerterPourUneMoleculeRetireeDeLaSurveillance() {
        // Arrange
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), AUJOURDHUI);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI);
        publierDansUneTransaction(administration(), false);

        // Act
        consommer();

        // Assert
        assertThat(ouvertes()).isEmpty();
    }

    @Test
    void doitDepisterLUsagerALaReceptionDUnAntibiogramme() {
        // Arrange
        meroDepuis(9);
        publierDansUneTransaction(new AntibiogrammeRecu(locataire, UUID.randomUUID(), UUID.randomUUID(), patient,
                Optional.empty(), UUID.randomUUID(), "FINAL", 1, AUJOURDHUI.atTime(6, 0), List.of()), false);

        // Act
        consommer();

        // Assert
        assertThat(ouvertes()).hasSize(1);
    }

    @Test
    void doitReinscrireEtDepisterLUsagerSuiviAuPassageQuotidien() {
        // Arrange
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), null);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(5), AUJOURDHUI);
        publierDansUneTransaction(administration(), false);
        consommer();
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI.minusDays(6));
        passage.passer();

        // Act
        consommer();

        // Assert
        assertThat(ouvertes()).singleElement().satisfies(alerte -> assertThat(alerte.motifArguments())
                .containsEntry("jours", "10"));
    }
}
