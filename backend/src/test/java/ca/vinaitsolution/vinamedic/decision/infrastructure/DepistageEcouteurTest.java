package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.InscrireUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReevaluerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.doublure.AlertesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.BoiteMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.decision.infrastructure.evenement.DepistageEcouteur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.PassageQuotidienAdaptateur;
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
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Écouteur du dépistage et passage quotidien hors base (ADR 0048) : l'usager de l'événement est inscrit à la boîte et suivi, sans
 * évaluation ni transaction propre ; le passage inscrit les usagers suivis de chaque tenant de chaque page ; un tenant en échec
 * est journalisé selon la nature de l'erreur, sans donnée, et n'empêche pas de servir les suivants.
 */
class DepistageEcouteurTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID patient = UUID.randomUUID();
    private final VoisinsDecision voisins = new VoisinsDecision();
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final BoiteMemoire boite = new BoiteMemoire(new AlertesMemoire(new ReglesMemoire()));
    private final DepistageEcouteur ecouteur = new DepistageEcouteur(new InscrireUsagerGestionnaire(boite, voisins, horloge));

    private static BoiteDepistage enPanne(RuntimeException panne) {
        return (BoiteDepistage) Proxy.newProxyInstance(BoiteDepistage.class.getClassLoader(), new Class<?>[] {BoiteDepistage.class},
                (instance, methode, arguments) -> {
                    throw panne;
                });
    }

    private PassageQuotidienAdaptateur passage(BoiteDepistage depot, List<String> tenants) {
        return new PassageQuotidienAdaptateur(pagination -> new Page<>(List.of(tenants.get(pagination.page() - 1)),
                pagination.page(), 1, tenants.size()), new ReevaluerGestionnaire(depot, voisins, horloge),
                new TransactionTemplate(new TransactionsSimulees()));
    }

    /** Usager inscrit puis dépisté : il ne reste que son suivi, au jour donné. */
    private void suivi(LocataireId tenant, PatientRef usager) {
        boite.inscrire(tenant, usager, AUJOURDHUI, MAINTENANT);
        boite.reserver(tenant, new BoiteDepistage.Reservation(MAINTENANT, Duration.ofMinutes(1), 10, 5)).forEach(boite::retirer);
    }

    @Test
    void doitInscrireEtSuivreLUsagerDUneAdministration() {
        // Act
        ecouteur.administration(new AdministrationEnregistree(locataire, UUID.randomUUID(), patient, Optional.empty(), "MERO",
                "IV", AUJOURDHUI, "AJOUT"));

        // Assert
        assertThat(boite.profondeur(locataire)).isEqualTo(1);
        assertThat(boite.suivi(locataire, new PatientRef(patient))).contains(AUJOURDHUI);
    }

    @Test
    void doitSuivreLUsagerDUnAntibiogrammeAuJourDuPrelevement() {
        // Act
        ecouteur.antibiogramme(new AntibiogrammeRecu(locataire, UUID.randomUUID(), UUID.randomUUID(), patient, Optional.empty(),
                UUID.randomUUID(), "FINAL", 1, LocalDateTime.of(AUJOURDHUI.minusDays(2), LocalTime.NOON), List.of()));

        // Assert
        assertThat(boite.suivi(locataire, new PatientRef(patient))).contains(AUJOURDHUI.minusDays(2));
    }

    @Test
    void doitIgnorerUnAntibiogrammeSansUsagerNiPrelevement() {
        // Act
        ecouteur.antibiogramme(new AntibiogrammeRecu(locataire, UUID.randomUUID(), UUID.randomUUID(), null, Optional.empty(),
                UUID.randomUUID(), "FINAL", 1, null, List.of()));

        // Assert
        assertThat(boite.profondeur(locataire)).isZero();
    }

    @Test
    void doitIgnorerUnAntibiogrammeSansPrelevement() {
        // Act
        ecouteur.antibiogramme(new AntibiogrammeRecu(locataire, UUID.randomUUID(), UUID.randomUUID(), patient,
                Optional.empty(), UUID.randomUUID(), "FINAL", 1, null, List.of()));

        // Assert
        assertThat(boite.profondeur(locataire)).isZero();
    }

    @Test
    void doitServirChaqueTenantDeChaquePageEtInscrireSesUsagersSuivis() {
        // Arrange
        LocataireId second = new LocataireId(UUID.randomUUID());
        suivi(locataire, new PatientRef(patient));
        suivi(second, new PatientRef(UUID.randomUUID()));
        JournalCapture capture = JournalCapture.de(PassageQuotidienAdaptateur.class);

        // Act
        passage(boite, List.of(locataire.valeur().toString(), second.valeur().toString())).passer();

        // Assert
        capture.close();
        assertThat(capture.lignes()).isEmpty();
        assertThat(boite.profondeur(locataire)).isEqualTo(1);
        assertThat(boite.profondeur(second)).isEqualTo(1);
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
}
