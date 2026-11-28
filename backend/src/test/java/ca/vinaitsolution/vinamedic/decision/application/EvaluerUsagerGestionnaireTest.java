package ca.vinaitsolution.vinamedic.decision.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.EvaluerUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.ReevaluerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReevaluerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.AlerteEmise;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.doublure.AlertesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.approuvee;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.brouillon;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.quotidiennes;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dépistage d'un usager (EF-10, EF-11, EF-24, ADR 0048) et passage quotidien : création, actualisation sans doublon,
 * réarmement d'un report échu, délai après clôture, priorité de l'échelle, module inactif, règle non approuvée.
 */
class EvaluerUsagerGestionnaireTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final ReglesMemoire regles = new ReglesMemoire();
    private final AlertesMemoire alertes = new AlertesMemoire(regles);
    private final VoisinsDecision voisins = new VoisinsDecision()
            .prises(patient, quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(9), AUJOURDHUI));
    private final HorlogeReglable horloge = new HorlogeReglable(MAINTENANT);
    private final EvaluerUsagerGestionnaire.Services services = new EvaluerUsagerGestionnaire.Services(voisins, voisins,
            UUID::randomUUID, horloge);
    private final EvaluerUsagerGestionnaire evaluation = new EvaluerUsagerGestionnaire(regles, alertes,
            new EvaluerUsagerGestionnaire.Depistage(voisins, voisins, voisins, PolitiquesDepistage.livrees()), services);
    private final ReevaluerGestionnaire passage = new ReevaluerGestionnaire(alertes, evaluation, voisins, services);
    private final EvaluerUsagerCommande commande = new EvaluerUsagerCommande(locataire, patient, Optional.of(AUJOURDHUI));

    private RegleDepistage regleDuree() {
        RegleDepistage regle = approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        regles.ajouter(regle);
        return regle;
    }

    private List<AlertePublieeVue> ouvertes() {
        return alertes.ouvertes(locataire, patient.valeur().toString(), new Pagination(1, 20)).elements();
    }

    private Alerte seule() {
        return alertes.parId(locataire, new AlerteId(ouvertes().getFirst().id())).orElseThrow();
    }

    @Test
    void doitEmettreUneAlerteAvecLaPrioriteDeLEchelleEtPublierAlerteEmise() {
        // Arrange
        RegleDepistage regle = regleDuree();

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(ouvertes()).singleElement().satisfies(alerte -> {
            assertThat(alerte.regle()).isEqualTo(regle.id().valeur());
            assertThat(alerte.prioriteRang()).isEqualTo(1);
            assertThat(alerte.motifArguments()).containsEntry("jours", "10").containsEntry("seuil", "7");
            assertThat(alerte.nature()).isEqualTo("ALERTE");
        });
        assertThat(voisins.publies()).singleElement().isInstanceOfSatisfying(AlerteEmise.class, emise ->
                assertThat(emise.raison()).isEqualTo(AlerteEmise.CREEE));
        assertThat(voisins.suivis()).containsEntry(patient, AUJOURDHUI);
    }

    @Test
    void doitActualiserSansDupliquerNiPublierAUneSecondeEvaluation() {
        // Arrange
        regleDuree();
        evaluation.traiter(commande);
        horloge.avancer(Duration.ofMinutes(5));

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(ouvertes()).singleElement().satisfies(alerte -> assertThat(alerte.constateLe())
                .isEqualTo(MAINTENANT.plusSeconds(300)));
        assertThat(voisins.publies()).hasSize(1);
    }

    @Test
    void doitReArmerAuConstatUneAlerteDontLeReportEstEchu() {
        // Arrange
        regleDuree();
        evaluation.traiter(commande);
        Alerte alerte = seule();
        alerte.reporter(AUJOURDHUI.plusDays(1), AUJOURDHUI, modification(alerte, REDACTEUR));
        alertes.enregistrer(alerte);
        horloge.avancer(Duration.ofDays(1));
        voisins.prises(patient, quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(9), AUJOURDHUI.plusDays(1)));

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(seule().suivi().etat()).isEqualTo(EtatAlerte.NOUVELLE);
        assertThat(voisins.publies()).last().isInstanceOfSatisfying(AlerteEmise.class, emise ->
                assertThat(emise.raison()).isEqualTo(AlerteEmise.REARMEE));
    }

    @Test
    void doitTaireLeConstatPendantLeDelaiApresUneImpertinence() {
        // Arrange
        regleDuree();
        evaluation.traiter(commande);
        Alerte alerte = seule();
        alerte.declarerImpertinente("Indication documentée", AUJOURDHUI, modification(alerte, REDACTEUR));
        alertes.enregistrer(alerte);

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(ouvertes()).isEmpty();
        assertThat(voisins.publies()).hasSize(1);
    }

    @Test
    void doitClasserHorsEchelleUnePrioriteRetireeDeLEchelle() {
        // Arrange
        regles.ajouter(approuvee(locataire, "DUREE", new ContenuRegle(TypeCritere.DUREE_DEPASSEE,
                new Parametres(Map.of("dureeMaxJours", "7")), "RETIREE", AUJOURDHUI, SUGGESTION, 7, true)));

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(ouvertes()).singleElement().satisfies(alerte -> assertThat(alerte.prioriteRang()).isEqualTo(9999));
    }

    @Test
    void doitIgnorerUneRegleNonApprouveeOuUnUsagerSansConstat() {
        // Arrange
        regles.ajouter(brouillon(locataire, "BROUILLON", dureeMax(7, AUJOURDHUI)));
        regles.ajouter(approuvee(locataire, "SURVEILLEE", new ContenuRegle(TypeCritere.MOLECULE_SURVEILLEE,
                new Parametres(Map.of("fenetreJours", "1", "molecules", "VANCO")), "FAIBLE", AUJOURDHUI, SUGGESTION, 0, true)));

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(ouvertes()).isEmpty();
    }

    @Test
    void doitNeRienEvaluerQuandLeModuleEstInactifPourLeTenant() {
        // Arrange
        regleDuree();
        voisins.inactif(EvaluerUsagerGestionnaire.MODULE);

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(ouvertes()).isEmpty();
        assertThat(voisins.suivis()).isEmpty();
    }

    @Test
    void doitReArmerLesReportsEchusPuisReevaluerLesUsagersSuivisAuPassageQuotidien() {
        // Arrange
        regleDuree();
        evaluation.traiter(commande);
        Alerte alerte = seule();
        alerte.reporter(AUJOURDHUI.plusDays(1), AUJOURDHUI, modification(alerte, REDACTEUR));
        alertes.enregistrer(alerte);
        horloge.avancer(Duration.ofDays(1));

        // Act
        passage.traiter(new ReevaluerCommande(locataire));

        // Assert
        assertThat(seule().suivi().etat()).isEqualTo(EtatAlerte.NOUVELLE);
        assertThat(alertes.historique(seule().id())).extracting(transition -> transition.etat())
                .containsExactly(EtatAlerte.NOUVELLE, EtatAlerte.REPORTEE, EtatAlerte.NOUVELLE);
        assertThat(voisins.publies()).last().isInstanceOfSatisfying(AlerteEmise.class, emise ->
                assertThat(emise.raison()).isEqualTo(AlerteEmise.REARMEE));
    }

    @Test
    void doitIgnorerLePassageQuotidienQuandLeModuleEstInactif() {
        // Arrange
        regleDuree();
        voisins.suivre(locataire, patient, AUJOURDHUI);
        voisins.inactif(EvaluerUsagerGestionnaire.MODULE);

        // Act
        passage.traiter(new ReevaluerCommande(locataire));

        // Assert
        assertThat(ouvertes()).isEmpty();
    }

    @Test
    void doitReevaluerUnUsagerSuiviSansReportEchu() {
        // Arrange
        regleDuree();
        voisins.suivre(locataire, patient, AUJOURDHUI.minusDays(1));

        // Act
        passage.traiter(new ReevaluerCommande(locataire));

        // Assert
        assertThat(ouvertes()).hasSize(1);
    }
}
