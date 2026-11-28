package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReevaluerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.doublure.AlertesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.BoiteMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.decision.infrastructure.config.ConfigurationPlanificationDecision;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.ConsommationBoiteAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.PassageQuotidienAdaptateur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.proprietes.ProprietesDecision;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Planification du dépistage sur son exécuteur dédié (ADR 0048) : passage quotidien au cron de la plateforme et consommation de
 * la boîte à intervalle, chacun coupé par sa propriété ; valeurs par défaut des réglages.
 */
class PlanificationDecisionTest {

    private static final ProprietesDecision.Boite BOITE_ACTIVE = new ProprietesDecision.Boite(true, Duration.ofSeconds(5), 10, 3,
            Duration.ofMinutes(1), Duration.ofMinutes(2));

    private final VoisinsDecision voisins = new VoisinsDecision();
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final ReglesMemoire regles = new ReglesMemoire();
    private final AlertesMemoire alertes = new AlertesMemoire(regles);
    private final BoiteMemoire boite = new BoiteMemoire(alertes);
    private final TransactionTemplate transaction = new TransactionTemplate(new TransactionsSimulees());
    private ConfigurationPlanificationDecision configuration;

    @AfterEach
    void arreter() {
        configuration.destroy();
    }

    private ConfigurationPlanificationDecision configuration(ProprietesDecision proprietes) {
        Page<String> aucun = new Page<>(List.of(), 1, 1, 0);
        PassageQuotidienAdaptateur passage = new PassageQuotidienAdaptateur((Pagination pagination) -> aucun,
                new ReevaluerGestionnaire(boite, voisins, horloge), transaction);
        ConsommationBoiteAdaptateur consommation = new ConsommationBoiteAdaptateur((Pagination pagination) -> aucun,
                new EvaluerUsagerGestionnaire(regles, alertes, new EvaluerUsagerGestionnaire.Depistage(voisins, voisins,
                        PolitiquesDepistage.livrees()), new EvaluerUsagerGestionnaire.Services(voisins, voisins, UUID::randomUUID,
                        horloge)), boite, new ConsommationBoiteAdaptateur.Moyens(transaction, horloge, new SimpleMeterRegistry(),
                proprietes.boite()));
        configuration = new ConfigurationPlanificationDecision(passage, consommation, proprietes, ZoneId.of("America/Toronto"));
        return configuration;
    }

    @Test
    void doitPlanifierLePassageEtLaBoiteSurLExecuteurDuDepistage() {
        // Arrange
        ConfigurationPlanificationDecision planification = configuration(new ProprietesDecision(true, null, BOITE_ACTIVE));

        // Act
        planification.afterSingletonsInstantiated();

        // Assert
        assertThat(planification.tachesPlanifiees()).isEqualTo(2);
    }

    @Test
    void doitNeRienPlanifierQuandLePassageEtLaBoiteSontCoupes() {
        // Arrange
        ConfigurationPlanificationDecision planification = configuration(new ProprietesDecision(false, "0 0 1 * * *", null));

        // Act
        planification.afterSingletonsInstantiated();

        // Assert
        assertThat(planification.tachesPlanifiees()).isZero();
    }

    @Test
    void doitPrendreLesValeursParDefautDesReglagesAbsents() {
        // Arrange
        configuration(new ProprietesDecision(false, null, null));

        // Act
        ProprietesDecision proprietes = new ProprietesDecision(true, " ", new ProprietesDecision.Boite(true, null, 0, 0, null, null));

        // Assert
        assertThat(proprietes.cron()).isEqualTo("0 15 0 * * *");
        assertThat(proprietes.boite()).isEqualTo(new ProprietesDecision.Boite(true, Duration.ofSeconds(5), 100, 5,
                Duration.ofMinutes(1), Duration.ofMinutes(2)));
    }

    @Test
    void doitGarderLesReglagesFournis() {
        // Arrange
        configuration(new ProprietesDecision(false, null, null));

        // Act
        ProprietesDecision proprietes = new ProprietesDecision(true, "0 0 1 * * *", BOITE_ACTIVE);

        // Assert
        assertThat(proprietes.cron()).isEqualTo("0 0 1 * * *");
        assertThat(proprietes.boite()).isEqualTo(BOITE_ACTIVE);
    }
}
