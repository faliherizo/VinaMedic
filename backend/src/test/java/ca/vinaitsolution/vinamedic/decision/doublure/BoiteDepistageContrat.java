package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.vue.UsagerADepisterVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat de la boîte du dépistage (ADR 0048), exécuté contre la doublure et contre l'adaptateur SQL sur PostgreSQL réel (LSP) :
 * une inscription par usager, réservation datée, bornée au tenant et à la taille du lot, retrait conditionnel à la séquence, échecs comptés, repoussés
 * puis écartés au-delà du maximum, inscriptions du passage quotidien en une écriture.
 */
public interface BoiteDepistageContrat {

    Duration RESERVATION = Duration.ofMinutes(2);
    String ERREUR = "IllegalStateException";

    BoiteDepistage boite();

    RegleRepository regles();

    AlerteRepository alertes();

    private List<UsagerADepisterVue> reserver(LocataireId locataire, Instant maintenant, int essaisMaximum) {
        return boite().reserver(locataire, new BoiteDepistage.Reservation(maintenant, RESERVATION, 10, essaisMaximum));
    }

    private UsagerADepisterVue inscritEtReserve(LocataireId locataire, PatientRef patient) {
        boite().inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        return reserver(locataire, MAINTENANT, 5).getFirst();
    }

    /** Usager réservé dont un premier essai a échoué, de nouveau dû à {@code MAINTENANT}, puis réservé de nouveau. */
    private UsagerADepisterVue repriseApresUnEchec(LocataireId locataire, PatientRef patient) {
        boite().echouer(inscritEtReserve(locataire, patient), MAINTENANT, ERREUR);
        return reserver(locataire, MAINTENANT, 5).getFirst();
    }

    private void alerteReportee(LocataireId locataire, PatientRef patient, RegleDepistage regle, LocalDate jusquAu) {
        Alerte alerte = DecisionFabrique.alerte(locataire, patient, regle.id());
        alertes().ajouter(alerte);
        Alerte relue = alertes().parId(locataire, alerte.id()).orElseThrow();
        relue.reporter(jusquAu, AUJOURDHUI, modification(relue, REDACTEUR));
        alertes().enregistrer(relue);
    }

    @Test
    default void doitNeGarderQuUneInscriptionParUsagerQuUneReinscriptionAvance() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        boite().inscrire(locataire, patient, AUJOURDHUI, MAINTENANT);
        boite().inscrire(locataire, patient, AUJOURDHUI.minusDays(1), MAINTENANT);

        // Act
        List<UsagerADepisterVue> lot = reserver(locataire, MAINTENANT, 5);

        // Assert
        assertThat(lot).singleElement().satisfies(usager -> {
            assertThat(usager.patient()).isEqualTo(patient);
            assertThat(usager.cause()).isEqualTo(BoiteDepistage.EVENEMENT);
            assertThat(usager.sequence()).isEqualTo(2);
            assertThat(usager.essais()).isZero();
        });
        assertThat(boite().profondeur(locataire)).isEqualTo(1);
    }

    /** Usagers inscrits ensemble, dus à {@code MAINTENANT}. */
    private void inscrire(LocataireId locataire, int nombre) {
        IntStream.range(0, nombre).forEach(rang -> boite().inscrire(locataire, new PatientRef(UUID.randomUUID()), AUJOURDHUI, MAINTENANT));
    }

    @Test
    default void doitBornerLaReservationALaTailleDuLotPuisReserverLeReste() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        inscrire(locataire, 12);
        List<UsagerADepisterVue> premier = reserver(locataire, MAINTENANT, 5);

        // Act
        List<UsagerADepisterVue> second = reserver(locataire, MAINTENANT, 5);

        // Assert
        assertThat(premier).hasSize(10);
        assertThat(second).hasSize(2).extracting(UsagerADepisterVue::patient)
                .doesNotContainAnyElementsOf(premier.stream().map(UsagerADepisterVue::patient).toList());
    }

    @Test
    default void doitEcarterUnUsagerDejaReserve() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        inscritEtReserve(locataire, new PatientRef(UUID.randomUUID()));

        // Act
        List<UsagerADepisterVue> lot = reserver(locataire, MAINTENANT.plusSeconds(1), 5);

        // Assert
        assertThat(lot).isEmpty();
    }

    @Test
    default void doitBornerLaReservationEtLaProfondeurAuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        LocataireId autre = new LocataireId(UUID.randomUUID());
        boite().inscrire(locataire, new PatientRef(UUID.randomUUID()), AUJOURDHUI, MAINTENANT);

        // Act
        List<UsagerADepisterVue> lot = reserver(autre, MAINTENANT, 5);

        // Assert
        assertThat(lot).isEmpty();
        assertThat(boite().profondeur(autre)).isZero();
    }

    @Test
    default void doitRetirerUnUsagerDepiste() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UsagerADepisterVue reserve = inscritEtReserve(locataire, new PatientRef(UUID.randomUUID()));

        // Act
        boolean retire = boite().retirer(reserve);

        // Assert
        assertThat(retire).isTrue();
        assertThat(boite().profondeur(locataire)).isZero();
    }

    @Test
    default void doitGarderUnUsagerReinscritPendantSonDepistage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        UsagerADepisterVue reserve = inscritEtReserve(locataire, patient);
        boite().inscrire(locataire, patient, AUJOURDHUI, MAINTENANT.plusSeconds(1));

        // Act
        boolean retire = boite().retirer(reserve);

        // Assert
        assertThat(retire).isFalse();
        assertThat(boite().profondeur(locataire)).isEqualTo(1);
    }

    @Test
    default void doitLibererPourLeLotSuivantUnUsagerReinscritPendantSonDepistage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        UsagerADepisterVue reserve = inscritEtReserve(locataire, patient);
        boite().inscrire(locataire, patient, AUJOURDHUI, MAINTENANT.plusSeconds(1));
        boite().retirer(reserve);

        // Act
        List<UsagerADepisterVue> lot = reserver(locataire, MAINTENANT.plusSeconds(1), 5);

        // Assert
        assertThat(lot).singleElement().satisfies(usager -> assertThat(usager.sequence()).isEqualTo(reserve.sequence() + 1));
    }

    @Test
    default void doitCompterUnEchec() {
        // Arrange
        UsagerADepisterVue reserve = inscritEtReserve(new LocataireId(UUID.randomUUID()), new PatientRef(UUID.randomUUID()));

        // Act
        int essais = boite().echouer(reserve, MAINTENANT.plusSeconds(60), "decision.regle.introuvable");

        // Assert
        assertThat(essais).isEqualTo(1);
    }

    @Test
    default void doitRepousserLEssaiSuivantUnEchec() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        boite().echouer(inscritEtReserve(locataire, new PatientRef(UUID.randomUUID())), MAINTENANT.plusSeconds(60), ERREUR);

        // Act
        List<UsagerADepisterVue> avant = reserver(locataire, MAINTENANT.plusSeconds(59), 5);

        // Assert
        assertThat(avant).isEmpty();
    }

    @Test
    default void doitReprendreUnUsagerEnEchecASonEssaiSuivant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        boite().echouer(inscritEtReserve(locataire, new PatientRef(UUID.randomUUID())), MAINTENANT.plusSeconds(60), ERREUR);

        // Act
        List<UsagerADepisterVue> lot = reserver(locataire, MAINTENANT.plusSeconds(60), 5);

        // Assert
        assertThat(lot).singleElement().satisfies(usager -> assertThat(usager.essais()).isEqualTo(1));
    }

    @Test
    default void doitEcarterSansLeRetirerUnUsagerAuMaximumDEssais() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        boite().echouer(repriseApresUnEchec(locataire, new PatientRef(UUID.randomUUID())), MAINTENANT, ERREUR);

        // Act
        List<UsagerADepisterVue> lot = reserver(locataire, MAINTENANT.plusSeconds(600), 2);

        // Assert
        assertThat(lot).isEmpty();
        assertThat(boite().profondeur(locataire)).isEqualTo(1);
    }

    @Test
    default void doitRemettreLesEssaisAZeroAUneReinscription() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        boite().echouer(repriseApresUnEchec(locataire, patient), MAINTENANT, ERREUR);
        boite().inscrire(locataire, patient, AUJOURDHUI, MAINTENANT.plusSeconds(1));

        // Act
        List<UsagerADepisterVue> lot = reserver(locataire, MAINTENANT.plusSeconds(1), 1);

        // Assert
        assertThat(lot).singleElement().satisfies(usager -> assertThat(usager.essais()).isZero());
    }

    @Test
    default void doitRendreZeroAUnEchecDUnUsagerReinscritPendantSonDepistage() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        UsagerADepisterVue reserve = inscritEtReserve(locataire, patient);
        boite().inscrire(locataire, patient, AUJOURDHUI, MAINTENANT.plusSeconds(1));

        // Act
        int essais = boite().echouer(reserve, MAINTENANT.plusSeconds(600), ERREUR);

        // Assert
        assertThat(essais).isZero();
        assertThat(boite().profondeur(locataire)).isEqualTo(1);
    }

    @Test
    default void doitReprendreUnUsagerDontLaReservationAExpire() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        inscritEtReserve(locataire, new PatientRef(UUID.randomUUID()));

        // Act
        List<UsagerADepisterVue> lot = reserver(locataire, MAINTENANT.plus(RESERVATION), 5);

        // Assert
        assertThat(lot).hasSize(1);
    }

    @Test
    default void doitInscrireEnUneEcritureLesSeulsUsagersSuivisRecents() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        boite().inscrire(locataire, new PatientRef(UUID.randomUUID()), AUJOURDHUI, MAINTENANT);
        boite().inscrire(locataire, new PatientRef(UUID.randomUUID()), AUJOURDHUI.minusDays(3), MAINTENANT);
        reserver(locataire, MAINTENANT, 5).forEach(boite()::retirer);

        // Act
        int inscrits = boite().inscrireSuivis(locataire, AUJOURDHUI.minusDays(1), MAINTENANT);

        // Assert
        assertThat(inscrits).isEqualTo(1);
        assertThat(boite().profondeur(locataire)).isEqualTo(1);
    }

    @Test
    default void doitInscrireUneFoisChaqueUsagerDontUnReportEstEchu() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        RegleDepistage regle = DecisionFabrique.brouillon(locataire, "DUREE", dureeMax(7, AUJOURDHUI));
        RegleDepistage autre = DecisionFabrique.brouillon(locataire, "AUTRE", dureeMax(7, AUJOURDHUI));
        regles().ajouter(regle);
        regles().ajouter(autre);
        PatientRef reporte = new PatientRef(UUID.randomUUID());
        alerteReportee(locataire, reporte, regle, AUJOURDHUI.plusDays(1));
        alerteReportee(locataire, reporte, autre, AUJOURDHUI.plusDays(2));
        alerteReportee(locataire, new PatientRef(UUID.randomUUID()), regle, AUJOURDHUI.plusDays(5));

        // Act
        int inscrits = boite().inscrireReportsEchus(locataire, AUJOURDHUI.plusDays(2), MAINTENANT);

        // Assert
        assertThat(inscrits).isEqualTo(1);
        assertThat(boite().profondeur(locataire)).isEqualTo(1);
    }
}
