package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.evenement.AlerteEmise;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.EtatAlerteIncompatible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TransitionAlerte;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.emission;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Alerte (EF-11) : nouvelle du jour, vue, report et réarmement, impertinence motivée, clôture, historique en ajout seul. */
class AlerteTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final PatientRef patient = new PatientRef(UUID.randomUUID());
    private final RegleId regle = new RegleId(UUID.randomUUID());
    private final Alerte alerte = DecisionFabrique.alerte(locataire, patient, regle);

    @Test
    void doitEmettreUneAlerteNouvelleDuJourSansAuteur() {
        // Act
        boolean nouvelleDuJour = alerte.estNouvelleDuJour(AUJOURDHUI);

        // Assert
        assertThat(nouvelleDuJour).isTrue();
        assertThat(alerte.estNouvelleDuJour(AUJOURDHUI.plusDays(1))).isFalse();
        assertThat(alerte.revision().auteur()).isEmpty();
        assertThat(alerte.versionChargee()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(alerte.transitionsEnregistrees()).isZero();
        assertThat(alerte.transitionsNouvelles()).containsExactly(TransitionAlerte.parLeDepistage(EtatAlerte.NOUVELLE, MAINTENANT));
        assertThat(alerte.locataire()).isEqualTo(locataire);
    }

    @Test
    void doitMarquerVueUneAlerteNouvelleEnFaisantSuccederLaRevision() {
        // Act
        alerte.marquerVue(modification(alerte, REDACTEUR));

        // Assert
        assertThat(alerte.suivi().etat()).isEqualTo(EtatAlerte.VUE);
        assertThat(alerte.estNouvelleDuJour(AUJOURDHUI)).isFalse();
        assertThat(alerte.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(alerte.transitionsNouvelles()).last().satisfies(transition -> assertThat(transition.par()).contains(REDACTEUR));
    }

    @Test
    void doitRefuserDeMarquerVueUneAlerteDejaVue() {
        // Arrange
        alerte.marquerVue(modification(alerte, REDACTEUR));

        // Act & Assert
        assertThatThrownBy(() -> alerte.marquerVue(modification(alerte, REDACTEUR))).isInstanceOf(EtatAlerteIncompatible.class);
    }

    @Test
    void doitReporterPuisRearmerAuConstatDeLaDateChoisieSansAuteur() {
        // Arrange
        alerte.reporter(AUJOURDHUI.plusDays(3), AUJOURDHUI, modification(alerte, REDACTEUR));

        // Act
        boolean rearmee = alerte.constater(emission("MERO"), AUJOURDHUI.plusDays(3), MAINTENANT);

        // Assert
        assertThat(rearmee).isTrue();
        assertThat(alerte.suivi().etat()).isEqualTo(EtatAlerte.NOUVELLE);
        assertThat(alerte.suivi().reporteeAu()).isEmpty();
        assertThat(alerte.estNouvelleDuJour(AUJOURDHUI.plusDays(3))).isTrue();
        assertThat(alerte.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(alerte.revision().auteur()).isEmpty();
        assertThat(alerte.estConstatee()).isTrue();
        assertThat(alerte.estModifiee()).isTrue();
    }

    @Test
    void doitLaisserReporteeUneAlerteDontLaDateNEstPasAtteinte() {
        // Arrange
        alerte.reporter(AUJOURDHUI.plusDays(3), AUJOURDHUI, modification(alerte, REDACTEUR));

        // Act
        boolean rearmee = alerte.constater(emission("VANCO"), AUJOURDHUI.plusDays(2), MAINTENANT.plusSeconds(60));

        // Assert
        assertThat(rearmee).isFalse();
        assertThat(alerte.suivi().etat()).isEqualTo(EtatAlerte.REPORTEE);
        assertThat(alerte.suivi().reporteeAu()).contains(AUJOURDHUI.plusDays(3));
        assertThat(alerte.emission().motif().arguments()).containsEntry("molecule", "VANCO");
        assertThat(alerte.suivi().constateLe()).isEqualTo(MAINTENANT.plusSeconds(60));
    }

    @Test
    void doitRearmerAuConstatUneAlerteDontLeReportEstEchu() {
        // Arrange
        alerte.reporter(AUJOURDHUI.plusDays(1), AUJOURDHUI, modification(alerte, REDACTEUR));

        // Act
        boolean rearmee = alerte.constater(emission("MERO"), AUJOURDHUI.plusDays(5), MAINTENANT);

        // Assert
        assertThat(rearmee).isTrue();
        assertThat(alerte.suivi().nouvelleDu()).isEqualTo(AUJOURDHUI.plusDays(5));
    }

    @Test
    void doitActualiserSansLaRearmerUneAlerteNouvelle() {
        // Act
        boolean rearmee = alerte.constater(emission("VANCO"), AUJOURDHUI, MAINTENANT);

        // Assert
        assertThat(rearmee).isFalse();
        assertThat(alerte.suivi().etat()).isEqualTo(EtatAlerte.NOUVELLE);
        assertThat(alerte.estConstatee()).isTrue();
        assertThat(alerte.estModifiee()).isFalse();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 366})
    void doitRefuserUnReportAvantDemainOuAuDelaDUnAn(Integer jours) {
        // Arrange
        LocalDate jusquAu = Optional.ofNullable(jours).map(AUJOURDHUI::plusDays).orElse(null);

        // Act & Assert
        assertThatThrownBy(() -> alerte.reporter(jusquAu, AUJOURDHUI, modification(alerte, REDACTEUR)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp("jusquAu", Alerte.REPORT_INVALIDE)));
    }

    @Test
    void doitDeclarerImpertinenteAvecSonMotifEtClore() {
        // Act
        alerte.declarerImpertinente("  Prophylaxie documentée  ", AUJOURDHUI, modification(alerte, REDACTEUR));

        // Assert
        assertThat(alerte.suivi().etat()).isEqualTo(EtatAlerte.IMPERTINENTE);
        assertThat(alerte.suivi().closeDu()).contains(AUJOURDHUI);
        assertThat(alerte.transitionsNouvelles()).last().satisfies(transition ->
                assertThat(transition.motif()).contains("Prophylaxie documentée"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {" ", "TROP_LONG"})
    void doitRefuserUnMotifDImpertinenceAbsentOuTropLong(String motif) {
        // Arrange
        String saisi = "TROP_LONG".equals(motif) ? "x".repeat(501) : motif;

        // Act & Assert
        assertThatThrownBy(() -> alerte.declarerImpertinente(saisi, AUJOURDHUI, modification(alerte, REDACTEUR)))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .containsExactly(new ErreurChamp("motif", Alerte.MOTIF_INVALIDE)));
    }

    @Test
    void doitTraiterUneAlerteOuverte() {
        // Act
        alerte.traiter(AUJOURDHUI, modification(alerte, REDACTEUR));

        // Assert
        assertThat(alerte.suivi().etat()).isEqualTo(EtatAlerte.TRAITEE);
        assertThat(alerte.suivi().closeDu()).contains(AUJOURDHUI);
    }

    @Test
    void doitRefuserDeTraiterUneAlerteClose() {
        // Arrange
        alerte.traiter(AUJOURDHUI, modification(alerte, REDACTEUR));

        // Act & Assert
        assertThatThrownBy(() -> alerte.traiter(AUJOURDHUI, modification(alerte, REDACTEUR)))
                .isInstanceOf(EtatAlerteIncompatible.class);
    }

    @Test
    void doitRefuserDeReporterUneAlerteClose() {
        // Arrange
        alerte.declarerImpertinente("non pertinente", AUJOURDHUI, modification(alerte, REDACTEUR));

        // Act & Assert
        assertThatThrownBy(() -> alerte.reporter(AUJOURDHUI.plusDays(1), AUJOURDHUI, modification(alerte, REDACTEUR)))
                .isInstanceOf(EtatAlerteIncompatible.class);
    }

    @Test
    void doitRefuserDeDeclarerImpertinenteUneAlerteClose() {
        // Arrange
        alerte.traiter(AUJOURDHUI, modification(alerte, REDACTEUR));

        // Act & Assert
        assertThatThrownBy(() -> alerte.declarerImpertinente("motif", AUJOURDHUI, modification(alerte, REDACTEUR)))
                .isInstanceOf(EtatAlerteIncompatible.class);
    }

    @Test
    void doitRefuserUnConstatSurUneAlerteClose() {
        // Arrange
        alerte.traiter(AUJOURDHUI, modification(alerte, REDACTEUR));

        // Act & Assert
        assertThatThrownBy(() -> alerte.constater(emission("MERO"), AUJOURDHUI, MAINTENANT))
                .isInstanceOf(EtatAlerteIncompatible.class);
    }

    @Test
    void doitRefuserUneActionPrepareeSurUneVersionDepassee() {
        // Arrange
        Modification perimee = new Modification(new VersionAgregat(5), REDACTEUR, MAINTENANT);

        // Act & Assert
        assertThatThrownBy(() -> alerte.marquerVue(perimee)).isInstanceOf(ModificationConcurrente.class);
    }

    @Test
    void doitPublierUnEvenementATypesNeutres() {
        // Act
        AlerteEmise evenement = alerte.evenement(AlerteEmise.CREEE, MAINTENANT);

        // Assert
        assertThat(evenement).isEqualTo(new AlerteEmise(locataire, alerte.id().valeur(), patient.valeur(), regle.valeur(),
                "DUREE_DEPASSEE", "ALERTE", "URGENTE", 1, AlerteEmise.CREEE, MAINTENANT));
    }
}
