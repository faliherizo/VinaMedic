package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.AlertesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.decision.infrastructure.planification.adaptateur.PassageQuotidienAdaptateur;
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

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.infrastructure.DonneesCliniquesEssai.AUJOURDHUI;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dépistage sur événement de bout en bout sur PostgreSQL réel (S1, ADR 0048) : une administration enregistrée (VM-04) ou un
 * antibiogramme reçu (VM-05) évalue l'usager après validation ; une transaction annulée n'évalue rien ; un événement rejoué ne
 * duplique rien ; une molécule retirée de la surveillance n'alerte plus (EF-24) ; le passage quotidien réévalue l'usager suivi.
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
    private AlertesUsagers alertes;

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

    @Test
    void doitEmettreUneAlerteApresValidationDeLaTransactionDeLAdministration() {
        // Arrange
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), null);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI);

        // Act
        publierDansUneTransaction(administration(), false);

        // Assert
        assertThat(ouvertes()).singleElement().satisfies(alerte -> {
            assertThat(alerte.motifArguments()).containsEntry("molecule", "MERO").containsEntry("jours", "10");
            assertThat(alerte.prioriteRang()).isEqualTo(1);
            assertThat(alerte.etat()).isEqualTo("NOUVELLE");
        });
    }

    @Test
    void doitNeRienEvaluerQuandLaTransactionDeLEvenementEstAnnulee() {
        // Arrange
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), null);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI);

        // Act
        publierDansUneTransaction(administration(), true);

        // Assert
        assertThat(ouvertes()).isEmpty();
    }

    @Test
    void doitNePasDupliquerLAlertePourUnEvenementRejoue() {
        // Arrange
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), null);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI);
        publierDansUneTransaction(administration(), false);

        // Act
        publierDansUneTransaction(administration(), false);

        // Assert
        assertThat(ouvertes()).hasSize(1);
    }

    @Test
    void doitCesserDAlerterPourUneMoleculeRetireeDeLaSurveillance() {
        // Arrange
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), AUJOURDHUI);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI);

        // Act
        publierDansUneTransaction(administration(), false);

        // Assert
        assertThat(ouvertes()).isEmpty();
    }

    @Test
    void doitEvaluerLUsagerALaReceptionDUnAntibiogramme() {
        // Arrange
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), null);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI);
        AntibiogrammeRecu antibiogramme = new AntibiogrammeRecu(locataire, UUID.randomUUID(), UUID.randomUUID(), patient,
                Optional.empty(), UUID.randomUUID(), "FINAL", 1, AUJOURDHUI.atTime(6, 0), List.of());

        // Act
        publierDansUneTransaction(antibiogramme, false);

        // Assert
        assertThat(ouvertes()).hasSize(1);
    }

    @Test
    void doitReevaluerLUsagerSuiviAuPassageQuotidien() {
        // Arrange
        DonneesCliniquesEssai.Molecule mero = donnees.antimicrobien("MERO", "J01DH02", AUJOURDHUI.minusDays(30), null);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(5), AUJOURDHUI);
        publierDansUneTransaction(administration(), false);
        donnees.administrations(patient, mero, AUJOURDHUI.minusDays(9), AUJOURDHUI.minusDays(6));

        // Act
        passage.passer();

        // Assert
        assertThat(ouvertes()).singleElement().satisfies(alerte -> assertThat(alerte.motifArguments())
                .containsEntry("jours", "10"));
    }
}
