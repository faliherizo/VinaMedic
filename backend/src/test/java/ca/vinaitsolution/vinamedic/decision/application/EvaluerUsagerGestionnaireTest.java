package ca.vinaitsolution.vinamedic.decision.application;

import java.math.BigDecimal;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueAjustementRenal;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.MesureSuivie;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.commande.EvaluerUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.InscrireUsagerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.ReevaluerCommande;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.EvaluerUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.InscrireUsagerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire.ReevaluerGestionnaire;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.UsagerADepisterVue;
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
import ca.vinaitsolution.vinamedic.decision.doublure.BoiteMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import ca.vinaitsolution.vinamedic.decision.doublure.ReglesMemoire;
import ca.vinaitsolution.vinamedic.decision.doublure.VoisinsDecision;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.ajustementRenal;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.approuvee;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.brouillon;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.quotidiennes;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Dépistage d'un usager (EF-10, EF-11, EF-24, ADR 0048), inscription et passage quotidien : création, actualisation sans
 * doublon, réarmement d'un report échu seulement si la règle se vérifie encore, délai après clôture, priorité de l'échelle,
 * module inactif, règle non approuvée ; usagers suivis et reports échus inscrits à la boîte du dépistage.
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
            new EvaluerUsagerGestionnaire.Depistage(voisins, voisins, PolitiquesDepistage.livrees()), services);
    private final BoiteMemoire boite = new BoiteMemoire(alertes);
    private final ReevaluerGestionnaire passage = new ReevaluerGestionnaire(boite, voisins, horloge);
    private final InscrireUsagerGestionnaire inscription = new InscrireUsagerGestionnaire(boite, voisins, horloge);
    private final EvaluerUsagerCommande commande = new EvaluerUsagerCommande(locataire, patient);

    private RegleDepistage regleDuree() {
        RegleDepistage regle = approuvee(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        regles.ajouter(regle);
        return regle;
    }

    private List<UsagerADepisterVue> reserverTout() {
        return boite.reserver(locataire, new BoiteDepistage.Reservation(horloge.maintenant(), Duration.ofMinutes(1), 100, 5));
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
    }

    @Test
    void doitAlerterSurUneCreatinineAuSeuilPendantUneMoleculeViseeEnCours() {
        // Arrange
        regles.ajouter(approuvee(locataire, "RENAL", ajustementRenal("MERO", "120", AUJOURDHUI)));
        voisins.mesures(patient, List.of(new MesureSuivie("CREAT", new BigDecimal("152"), "µmol/L", AUJOURDHUI.atTime(7, 30))));

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(ouvertes()).singleElement().satisfies(alerte -> {
            assertThat(alerte.motifCode()).isEqualTo(PolitiqueAjustementRenal.MOTIF);
            assertThat(alerte.motifArguments()).containsEntry("valeur", "152").containsEntry("seuil", "120");
        });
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
    }

    @Test
    void doitLaisserReporteeUneAlerteEchueDontLaRegleNeSeVerifiePlus() {
        // Arrange
        regleDuree();
        evaluation.traiter(commande);
        Alerte alerte = seule();
        alerte.reporter(AUJOURDHUI.plusDays(1), AUJOURDHUI, modification(alerte, REDACTEUR));
        alertes.enregistrer(alerte);
        horloge.avancer(Duration.ofDays(1));
        voisins.prises(patient, quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(2), AUJOURDHUI.plusDays(1)));

        // Act
        evaluation.traiter(commande);

        // Assert
        assertThat(seule().suivi().etat()).isEqualTo(EtatAlerte.REPORTEE);
        assertThat(voisins.publies()).hasSize(1);
    }

    @Test
    void doitInscrireAuPassageQuotidienLesUsagersSuivisRecentsEtCeuxDesReportsEchus() {
        // Arrange
        RegleDepistage regle = regleDuree();
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        reserverTout().forEach(boite::retirer);
        Alerte reportee = DecisionFabrique.alerte(locataire, new PatientRef(UUID.randomUUID()), regle.id());
        alertes.ajouter(reportee);
        Alerte relue = alertes.parId(locataire, reportee.id()).orElseThrow();
        relue.reporter(AUJOURDHUI.plusDays(1), AUJOURDHUI, modification(relue, REDACTEUR));
        alertes.enregistrer(relue);
        horloge.avancer(Duration.ofDays(1));

        // Act
        int inscrits = passage.traiter(new ReevaluerCommande(locataire));

        // Assert
        assertThat(inscrits).isEqualTo(2);
        assertThat(reserverTout()).extracting(UsagerADepisterVue::cause)
                .containsExactlyInAnyOrder(BoiteDepistage.PASSAGE_QUOTIDIEN, BoiteDepistage.REPORT_ECHU);
    }

    @Test
    void doitIgnorerLePassageQuotidienQuandLeModuleEstInactif() {
        // Arrange
        boite.inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        reserverTout().forEach(boite::retirer);
        voisins.inactif(EvaluerUsagerGestionnaire.MODULE);

        // Act
        int inscrits = passage.traiter(new ReevaluerCommande(locataire));

        // Assert
        assertThat(inscrits).isZero();
        assertThat(boite.profondeur(locataire)).isZero();
    }

    @Test
    void doitInscrireEtSuivreLUsagerDUneDonneeRecue() {
        // Act
        inscription.traiter(new InscrireUsagerCommande(locataire, patient, AUJOURDHUI.minusDays(2)));

        // Assert
        assertThat(boite.profondeur(locataire)).isEqualTo(1);
        assertThat(boite.suivi(locataire, patient)).contains(AUJOURDHUI.minusDays(2));
    }

    @Test
    void doitNeRienInscrireQuandLeModuleEstInactif() {
        // Arrange
        voisins.inactif(EvaluerUsagerGestionnaire.MODULE);

        // Act
        inscription.traiter(new InscrireUsagerCommande(locataire, patient, AUJOURDHUI));

        // Assert
        assertThat(boite.profondeur(locataire)).isZero();
        assertThat(boite.suivi(locataire, patient)).isEmpty();
    }
}
