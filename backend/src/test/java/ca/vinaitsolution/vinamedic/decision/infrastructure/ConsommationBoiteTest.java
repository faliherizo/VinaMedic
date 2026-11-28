package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.AlertesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.BoiteMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.ConsommationBoiteAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import ca.vinaitsolution.vinamedic.support.JournalCapture;
import ch.qos.logback.classic.Level;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.approuvee;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.quotidiennes;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Consommation de la boîte du dépistage hors base (ADR 0048) : chaque usager dû est évalué puis retiré ; un échec garde l'usager,
 * repousse son essai, se journalise sans donnée et se signale au maximum d'essais ; un tenant illisible n'empêche pas de servir
 * les suivants ; dépistages réussis, en échec, signalés et profondeur de la boîte sont mesurés.
 */
class ConsommationBoiteTest {

    private static final ProprietesDecision.Boite REGLAGES = new ProprietesDecision.Boite(true, Duration.ofSeconds(5), 10, 3,
            Duration.ofMinutes(1), Duration.ofMinutes(2));

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final ReglesMemoire regles = new ReglesMemoire();
    private final AlertesMemoire alertes = new AlertesMemoire(regles);
    private final BoiteMemoire boite = new BoiteMemoire(alertes);
    private final VoisinsDecision voisins = new VoisinsDecision()
            .prises(patient, quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(9), AUJOURDHUI));
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final SimpleMeterRegistry mesures = new SimpleMeterRegistry();

    /** Erreur métier dont le code dépasse la colonne de la dernière erreur : il est tronqué. */
    private static final class RefusAuCodeLong extends ExceptionMetier {

        RefusAuCodeLong() {
            super("decision.".repeat(10));
        }
    }

    private static RegleRepository enPanne(RuntimeException panne) {
        return (RegleRepository) Proxy.newProxyInstance(RegleRepository.class.getClassLoader(), new Class<?>[] {RegleRepository.class},
                (instance, methode, arguments) -> {
                    throw panne;
                });
    }

    /** Boîte dont l'écriture de l'échec est indisponible ; le reste délègue à la doublure. */
    private BoiteDepistage echecNonConsigne() {
        return (BoiteDepistage) Proxy.newProxyInstance(BoiteDepistage.class.getClassLoader(), new Class<?>[] {BoiteDepistage.class},
                (instance, methode, arguments) -> {
                    if ("echouer".equals(methode.getName())) {
                        throw new DataAccessResourceFailureException("base");
                    }
                    try {
                        return methode.invoke(boite, arguments);
                    } catch (InvocationTargetException cause) {
                        throw cause.getCause();
                    }
                });
    }

    private ConsommationBoiteAdaptateur consommation(RegleRepository depot, BoiteDepistage depotBoite, List<String> tenants,
                                                     ProprietesDecision.Boite reglages) {
        EvaluerUsagerGestionnaire evaluation = new EvaluerUsagerGestionnaire(depot, alertes, new EvaluerUsagerGestionnaire.Depistage(
                voisins, voisins, PolitiquesDepistage.livrees()), new EvaluerUsagerGestionnaire.Services(voisins, voisins,
                UUID::randomUUID, horloge));
        return new ConsommationBoiteAdaptateur((Pagination pagination) -> new Page<>(List.of(tenants.get(pagination.page() - 1)),
                pagination.page(), 1, tenants.size()), evaluation, depotBoite, new ConsommationBoiteAdaptateur.Moyens(
                new TransactionTemplate(new TransactionsSimulees()), horloge, mesures, reglages));
    }

    private ConsommationBoiteAdaptateur consommation(RegleRepository depot) {
        return consommation(depot, boite, List.of(locataire.valeur().toString()), REGLAGES);
    }

    private double mesure(String nom) {
        return mesures.counter(nom).count();
    }

    @Test
    void doitEvaluerEtRetirerChaqueUsagerDuEtMesurerLesDepistagesReussis() {
        // Arrange
        regles.ajouter(approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI)));
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        ConsommationBoiteAdaptateur consommation = consommation(regles);

        // Act
        consommation.consommer();

        // Assert
        assertThat(alertes.ouvertes(locataire, patient.valeur().toString(), new Pagination(1, 20)).elements()).hasSize(1);
        assertThat(boite.profondeur(locataire)).isZero();
        assertThat(mesure(ConsommationBoiteAdaptateur.REUSSIS)).isEqualTo(1);
        assertThat(mesures.get(ConsommationBoiteAdaptateur.PROFONDEUR).gauge().value()).isZero();
    }

    @Test
    void doitGarderUnUsagerEnEchecRepousserSonEssaiEtLeJournaliserSansDonnee() {
        // Arrange
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        ConsommationBoiteAdaptateur consommation = consommation(enPanne(new RegleIntrouvable()));
        JournalCapture capture = JournalCapture.de(ConsommationBoiteAdaptateur.class);

        // Act
        consommation.consommer();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Dépistage en échec, essai 1 : decision.regle.introuvable");
        });
        assertThat(boite.profondeur(locataire)).isEqualTo(1);
        assertThat(boite.erreur(locataire, patient)).contains(RegleIntrouvable.CODE);
        assertThat(mesure(ConsommationBoiteAdaptateur.ECHECS)).isEqualTo(1);
        assertThat(mesures.get(ConsommationBoiteAdaptateur.PROFONDEUR).gauge().value()).isEqualTo(1);
    }

    @Test
    void doitNePasReprendreAvantSonDelaiUnUsagerEnEchec() {
        // Arrange
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        ConsommationBoiteAdaptateur consommation = consommation(enPanne(new IllegalStateException("imprévue")));
        consommation.consommer();
        horloge.avancer(Duration.ofSeconds(59));

        // Act
        consommation.consommer();

        // Assert
        assertThat(mesure(ConsommationBoiteAdaptateur.ECHECS)).isEqualTo(1);
    }

    @Test
    void doitSignalerUnUsagerAuMaximumDEssais() {
        // Arrange
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        ConsommationBoiteAdaptateur consommation = consommation(enPanne(new IllegalStateException("imprévue")), boite,
                List.of(locataire.valeur().toString()), new ProprietesDecision.Boite(true, null, 10, 1, Duration.ZERO, null));
        JournalCapture capture = JournalCapture.de(ConsommationBoiteAdaptateur.class);

        // Act
        consommation.consommer();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.ERROR);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Dépistage signalé après 1 essais en échec : IllegalStateException");
        });
        assertThat(mesure(ConsommationBoiteAdaptateur.SIGNALES)).isEqualTo(1);
        assertThat(boite.profondeur(locataire)).isEqualTo(1);
    }

    @Test
    void doitTronquerLeCodeDUneErreurTropLongue() {
        // Arrange
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        ConsommationBoiteAdaptateur consommation = consommation(enPanne(new RefusAuCodeLong()));

        // Act
        consommation.consommer();

        // Assert
        assertThat(boite.erreur(locataire, patient)).hasValueSatisfying(erreur -> assertThat(erreur).hasSize(80));
    }

    @Test
    void doitJournaliserUnEchecQuiNePeutEtreConsigne() {
        // Arrange
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        ConsommationBoiteAdaptateur consommation = consommation(enPanne(new RegleIntrouvable()), echecNonConsigne(),
                List.of(locataire.valeur().toString()), REGLAGES);
        JournalCapture capture = JournalCapture.de(ConsommationBoiteAdaptateur.class);

        // Act
        consommation.consommer();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> assertThat(ligne.getFormattedMessage())
                .isEqualTo("Échec du dépistage non consigné (DataAccessResourceFailureException) : decision.regle.introuvable"));
    }

    @Test
    void doitJournaliserUnTenantIllisibleEtServirLesSuivantsDeChaquePage() {
        // Arrange
        regles.ajouter(approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI)));
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        ConsommationBoiteAdaptateur consommation = consommation(regles, boite, List.of("pas-un-tenant", locataire.valeur().toString()),
                REGLAGES);
        JournalCapture capture = JournalCapture.de(ConsommationBoiteAdaptateur.class);

        // Act
        consommation.consommer();

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(Level.WARN);
            assertThat(ligne.getFormattedMessage()).isEqualTo("Boîte du dépistage indisponible pour ce tenant : IllegalArgumentException");
        });
        assertThat(boite.profondeur(locataire)).isZero();
    }
}
