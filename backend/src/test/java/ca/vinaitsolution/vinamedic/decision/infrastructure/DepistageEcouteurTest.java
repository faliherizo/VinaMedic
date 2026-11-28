package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReevaluerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.AlertesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.decision.infrastructure.config.ConfigurationPlanificationDecision;
import ca.vinaitsolution.vinamedic.decision.infrastructure.evenement.DepistageEcouteur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.PassageQuotidienAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.evenement.AntibiogrammeRecu;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.evenement.AdministrationEnregistree;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import ca.vinaitsolution.vinamedic.support.JournalCapture;
import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Écouteur du dépistage et passage quotidien hors base (ADR 0048) : l'usager de l'événement est évalué et suivi ; une erreur
 * d'évaluation est journalisée selon sa nature, sans donnée, et ne remonte jamais à la réception ; un tenant en échec n'empêche
 * pas de servir les suivants ; la cadence vient de la configuration.
 */
class DepistageEcouteurTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID patient = UUID.randomUUID();
    private final VoisinsDecision voisins = new VoisinsDecision();
    private final ReglesMemoire regles = new ReglesMemoire();
    private final EvaluerUsagerGestionnaire.Services services = new EvaluerUsagerGestionnaire.Services(voisins, voisins,
            UUID::randomUUID, new HorlogeReglable(MAINTENANT));
    private final EvaluerUsagerGestionnaire.Depistage depistage = new EvaluerUsagerGestionnaire.Depistage(voisins, voisins, voisins,
            PolitiquesDepistage.livrees());
    private final TransactionTemplate transaction = new TransactionTemplate(new TransactionsSimulees());

    /** Gestionnaire de transactions sans base : chaque transaction réussit. */
    private static final class TransactionsSimulees implements PlatformTransactionManager {

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            // Aucune base : rien à valider.
        }

        @Override
        public void rollback(TransactionStatus status) {
            // Aucune base : rien à annuler.
        }
    }

    private static RegleRepository enPanne(RuntimeException panne) {
        return (RegleRepository) Proxy.newProxyInstance(RegleRepository.class.getClassLoader(), new Class<?>[] {RegleRepository.class},
                (instance, methode, arguments) -> {
                    throw panne;
                });
    }

    private DepistageEcouteur ecouteur(RegleRepository depot) {
        return new DepistageEcouteur(new EvaluerUsagerGestionnaire(depot, new AlertesMemoire(regles), depistage, services),
                transaction);
    }

    @Test
    void doitSuivreEtEvaluerLUsagerDUneAdministration() {
        // Act
        ecouteur(regles).administration(new AdministrationEnregistree(locataire, UUID.randomUUID(), patient, Optional.empty(), "MERO",
                "IV", AUJOURDHUI, "AJOUT"));

        // Assert
        assertThat(voisins.suivis()).containsEntry(new PatientRef(patient), AUJOURDHUI);
    }

    @Test
    void doitSuivreLUsagerDUnAntibiogrammeAuJourDuPrelevement() {
        // Act
        ecouteur(regles).antibiogramme(new AntibiogrammeRecu(locataire, UUID.randomUUID(), UUID.randomUUID(), patient, Optional.empty(),
                UUID.randomUUID(), "FINAL", 1, LocalDateTime.of(AUJOURDHUI.minusDays(2), LocalTime.NOON), List.of()));

        // Assert
        assertThat(voisins.suivis()).containsEntry(new PatientRef(patient), AUJOURDHUI.minusDays(2));
    }

    @Test
    void doitIgnorerUnAntibiogrammeSansUsagerNiPrelevement() {
        // Act
        ecouteur(regles).antibiogramme(new AntibiogrammeRecu(locataire, UUID.randomUUID(), UUID.randomUUID(), null, Optional.empty(),
                UUID.randomUUID(), "FINAL", 1, null, List.of()));

        // Assert
        assertThat(voisins.suivis()).isEmpty();
    }

    @Test
    void doitIgnorerUnAntibiogrammeSansPrelevement() {
        // Act
        ecouteur(regles).antibiogramme(new AntibiogrammeRecu(locataire, UUID.randomUUID(), UUID.randomUUID(), patient,
                Optional.empty(), UUID.randomUUID(), "FINAL", 1, null, List.of()));

        // Assert
        assertThat(voisins.suivis()).isEmpty();
    }

    static Stream<Arguments> pannes() {
        return Stream.of(Arguments.of(new DataAccessResourceFailureException("base"), Level.WARN,
                        "Dépistage interrompu : DataAccessResourceFailureException"),
                Arguments.of(new RegleIntrouvable(), Level.WARN, "Dépistage refusé : decision.regle.introuvable"),
                Arguments.of(new IllegalStateException("imprévue"), Level.ERROR, "Dépistage en échec"));
    }

    @ParameterizedTest
    @MethodSource("pannes")
    void doitJournaliserUneEvaluationEnEchecSansLaPropager(RuntimeException panne, Level niveau, String message) {
        // Arrange
        DepistageEcouteur ecouteur = ecouteur(enPanne(panne));
        JournalCapture capture = JournalCapture.de(DepistageEcouteur.class);

        // Act
        ecouteur.administration(new AdministrationEnregistree(locataire, UUID.randomUUID(), patient, Optional.empty(), "MERO", "IV",
                AUJOURDHUI, "AJOUT"));

        // Assert
        capture.close();
        assertThat(capture.lignes()).singleElement().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(niveau);
            assertThat(ligne.getFormattedMessage()).isEqualTo(message);
        });
    }

    private PassageQuotidienAdaptateur passage(RegleRepository depot, List<String> tenants) {
        EvaluerUsagerGestionnaire evaluation = new EvaluerUsagerGestionnaire(depot, new AlertesMemoire(regles), depistage, services);
        return new PassageQuotidienAdaptateur(pagination -> new Page<>(List.of(tenants.get(pagination.page() - 1)),
                pagination.page(), 1, tenants.size()), new ReevaluerGestionnaire(new AlertesMemoire(regles), evaluation, voisins,
                services), transaction);
    }

    @Test
    void doitServirChaqueTenantDeChaquePageEtReevaluerSesUsagersSuivis() {
        // Arrange
        voisins.suivre(locataire, new PatientRef(patient), AUJOURDHUI);
        JournalCapture capture = JournalCapture.de(PassageQuotidienAdaptateur.class);

        // Act
        passage(regles, List.of(locataire.valeur().toString(), UUID.randomUUID().toString())).passer();

        // Assert
        capture.close();
        assertThat(capture.lignes()).isEmpty();
    }

    static Stream<Arguments> pannesDuPassage() {
        return Stream.of(Arguments.of(new DataAccessResourceFailureException("base"), Level.WARN,
                        "Passage du dépistage interrompu pour ce tenant : DataAccessResourceFailureException"),
                Arguments.of(new RegleIntrouvable(), Level.WARN, "Passage du dépistage refusé pour ce tenant : decision.regle.introuvable"),
                Arguments.of(new IllegalStateException("imprévue"), Level.ERROR, "Passage du dépistage en échec pour ce tenant"));
    }

    @ParameterizedTest
    @MethodSource("pannesDuPassage")
    void doitJournaliserUnTenantEnEchecEtServirLesSuivants(RuntimeException panne, Level niveau, String message) {
        // Arrange
        voisins.suivre(locataire, new PatientRef(patient), AUJOURDHUI);
        PassageQuotidienAdaptateur passage = passage(enPanne(panne), List.of(locataire.valeur().toString(), "pas-un-tenant"));
        JournalCapture capture = JournalCapture.de(PassageQuotidienAdaptateur.class);

        // Act
        passage.passer();

        // Assert
        capture.close();
        assertThat(capture.lignes()).hasSize(2).first().satisfies(ligne -> {
            assertThat(ligne.getLevel()).isEqualTo(niveau);
            assertThat(ligne.getFormattedMessage()).isEqualTo(message);
        });
    }

    @Test
    void doitPlanifierLePassageSelonLeCronDansLeFuseauDeLaPlateforme() {
        // Arrange
        ConfigurationPlanificationDecision configuration = new ConfigurationPlanificationDecision(passage(regles, List.of()),
                new ProprietesDecision(true, null), ZoneId.of("America/Toronto"));
        ScheduledTaskRegistrar registre = new ScheduledTaskRegistrar();

        // Act
        configuration.configureTasks(registre);

        // Assert
        assertThat(registre.getTriggerTaskList()).singleElement().satisfies(tache -> assertThat(tache.getTrigger().toString())
                .contains("0 15 0 * * *"));
        assertThat(new ProprietesDecision(true, "0 0 1 * * *").cron()).isEqualTo("0 0 1 * * *");
    }
}
