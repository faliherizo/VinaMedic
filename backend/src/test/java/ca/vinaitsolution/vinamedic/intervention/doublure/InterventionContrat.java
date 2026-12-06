package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.AlerteDejaTraitee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.AlerteRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Correction;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EntreeHistorique;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.FiltresInterventions;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Saisie;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Texte;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.ACCEPTEE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.DESESCALADE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.MEDECIN;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.PHARMACIENNE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.RECOMMANDATION;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.REFUSEE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.modification;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.suivi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Contrat des ports du module intervention, exécuté contre la doublure et contre Spring Data JPA / SQL sur PostgreSQL réel (LSP) :
 * historique relu à l'identique, écriture conditionnelle à la version chargée, une intervention par alerte, lectures filtrées,
 * paginées et bornées au tenant.
 */
public interface InterventionContrat {

    InterventionRepository interventions();

    InterventionLecture lecture();

    private Intervention consignee(LocataireId locataire, PatientRef patient, int minutes) {
        Intervention intervention = Intervention.consigner(new Intervention.Identite(new InterventionId(UUID.randomUUID()), locataire,
                patient, Optional.empty()), new Saisie(DESESCALADE, RECOMMANDATION, Optional.empty()),
                new EntreeHistorique.Ecriture(MAINTENANT.plusSeconds(60L * minutes), PHARMACIENNE), AUJOURDHUI);
        interventions().ajouter(intervention);
        return intervention;
    }

    private Intervention consigneeLe(LocataireId locataire, PatientRef patient, LocalDate le) {
        Intervention intervention = Intervention.consigner(new Intervention.Identite(new InterventionId(UUID.randomUUID()), locataire,
                patient, Optional.empty()), new Saisie(DESESCALADE, RECOMMANDATION, Optional.empty()),
                new EntreeHistorique.Ecriture(MAINTENANT.plusSeconds(le.toEpochDay() - AUJOURDHUI.toEpochDay()), PHARMACIENNE), le);
        interventions().ajouter(intervention);
        return intervention;
    }

    @Test
    default void doitRelireLHistoriqueEtLEtatEnregistres() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Intervention intervention = consignee(locataire, new PatientRef(UUID.randomUUID()), 0);
        Intervention chargee = interventions().parId(locataire, intervention.id()).orElseThrow();
        chargee.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(chargee, MEDECIN));
        interventions().enregistrer(chargee);

        // Act
        Intervention relue = interventions().parId(locataire, intervention.id()).orElseThrow();

        // Assert
        assertThat(relue.historique()).isEqualTo(chargee.historique());
        assertThat(relue.revision()).isEqualTo(chargee.revision());
        assertThat(relue.resultat()).contains(ACCEPTEE);
        assertThat(relue.entreesNouvelles()).isEmpty();
    }

    @Test
    default void doitRefuserUneEcritureSurUneVersionDepassee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Intervention intervention = consignee(locataire, new PatientRef(UUID.randomUUID()), 0);
        Intervention premiere = interventions().parId(locataire, intervention.id()).orElseThrow();
        Intervention seconde = interventions().parId(locataire, intervention.id()).orElseThrow();
        premiere.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(premiere, MEDECIN));
        interventions().enregistrer(premiere);
        seconde.suivre(suivi(AUJOURDHUI, REFUSEE), AUJOURDHUI, modification(seconde, PHARMACIENNE));

        // Act & Assert
        assertThatThrownBy(() -> interventions().enregistrer(seconde)).isInstanceOf(ModificationConcurrente.class)
                .extracting(erreur -> ((ModificationConcurrente) erreur).sujetAuteur()).isEqualTo(Optional.of(MEDECIN.sujet()));
    }

    @Test
    default void doitTenirPourIntrouvableLInterventionDUnAutreTenant() {
        // Arrange
        Intervention intervention = consignee(new LocataireId(UUID.randomUUID()), new PatientRef(UUID.randomUUID()), 0);
        Intervention ailleurs = new Intervention(new Intervention.Identite(intervention.id(), new LocataireId(UUID.randomUUID()),
                intervention.identite().patient(), Optional.empty()), intervention.historique(), intervention.revision());
        ailleurs.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(ailleurs, MEDECIN));

        // Act & Assert
        assertThatThrownBy(() -> interventions().enregistrer(ailleurs)).isInstanceOf(InterventionIntrouvable.class);
    }

    @Test
    default void doitRefuserUneSecondeInterventionPourLaMemeAlerte() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        AlerteRef alerte = new AlerteRef(UUID.randomUUID());
        interventions().ajouter(InterventionFabrique.consignee(InterventionFabrique.identite(locataire, patient, alerte)));
        Intervention seconde = InterventionFabrique.consignee(InterventionFabrique.identite(locataire, patient, alerte));

        // Act & Assert
        assertThatThrownBy(() -> interventions().ajouter(seconde)).isInstanceOf(AlerteDejaTraitee.class);
    }

    @Test
    default void doitListerDeLaPlusRecenteALaPlusAncienneEtFiltrer() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        Intervention ancienne = consignee(locataire, patient, 0);
        Intervention recente = consignee(locataire, new PatientRef(UUID.randomUUID()), 5);
        Intervention suivie = interventions().parId(locataire, ancienne.id()).orElseThrow();
        suivie.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(suivie, MEDECIN));
        interventions().enregistrer(suivie);
        consignee(new LocataireId(UUID.randomUUID()), patient, 9);

        // Act
        Page<InterventionResumeVue> toutes = lecture().lister(locataire, CriteresInterventions.AUCUN, new Pagination(1, 20));

        // Assert
        assertThat(toutes.total()).isEqualTo(2);
        assertThat(toutes.elements()).extracting(InterventionResumeVue::id).containsExactly(recente.id().valeur(), ancienne.id().valeur());
        assertThat(lecture().lister(locataire, new CriteresInterventions(Optional.of(patient.valeur()), new FiltresInterventions(
                Set.of("DESESCALADE"), Set.of("ACCEPTEE"), Set.of(), Optional.empty(), Optional.empty()), false, Optional.empty()),
                new Pagination(1, 20)).elements()).singleElement()
                .satisfies(resume -> assertThat(resume.etat().resultat()).map(valeur -> valeur.code()).contains("ACCEPTEE"));
        assertThat(lecture().lister(locataire, new CriteresInterventions(Optional.empty(), FiltresInterventions.AUCUN, true,
                Optional.empty()), new Pagination(1, 20)).elements()).extracting(InterventionResumeVue::id).containsExactly(recente.id().valeur());
        assertThat(lecture().lister(locataire, CriteresInterventions.AUCUN, new Pagination(2, 1)).elements())
                .extracting(InterventionResumeVue::id).containsExactly(ancienne.id().valeur());
    }

    @Test
    default void doitCombinerTypesResultatsPeriodeEtUsagersDesUnites() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef premier = new PatientRef(UUID.randomUUID());
        PatientRef second = new PatientRef(UUID.randomUUID());
        Intervention avant = consigneeLe(locataire, premier, AUJOURDHUI.minusDays(10));
        Intervention debut = consigneeLe(locataire, premier, AUJOURDHUI.minusDays(5));
        Intervention fin = consigneeLe(locataire, second, AUJOURDHUI.minusDays(1));
        consigneeLe(locataire, second, AUJOURDHUI);
        FiltresInterventions periode = new FiltresInterventions(Set.of("DESESCALADE", "ARRET"), Set.of(), Set.of(),
                Optional.of(AUJOURDHUI.minusDays(5)), Optional.of(AUJOURDHUI.minusDays(1)));

        // Act
        Page<InterventionResumeVue> page = lecture().lister(locataire, new CriteresInterventions(Optional.empty(), periode, false,
                Optional.of(Set.of(premier.valeur(), second.valeur()))), new Pagination(1, 20));

        // Assert
        assertThat(page.elements()).extracting(InterventionResumeVue::id).containsExactly(fin.id().valeur(), debut.id().valeur());
        assertThat(lecture().lister(locataire, new CriteresInterventions(Optional.empty(), periode, false,
                Optional.of(Set.of(second.valeur()))), new Pagination(1, 20)).elements()).extracting(InterventionResumeVue::id)
                .containsExactly(fin.id().valeur());
        assertThat(lecture().lister(locataire, new CriteresInterventions(Optional.empty(), FiltresInterventions.AUCUN, false,
                Optional.of(Set.of())), new Pagination(1, 20)).total()).isZero();
        assertThat(lecture().lister(locataire, new CriteresInterventions(Optional.empty(), new FiltresInterventions(Set.of(),
                Set.of("ACCEPTEE", "REFUSEE"), Set.of(), Optional.empty(), Optional.of(AUJOURDHUI.minusDays(10))), false,
                Optional.empty()), new Pagination(1, 20)).total()).isZero();
        assertThat(lecture().lister(locataire, new CriteresInterventions(Optional.empty(), new FiltresInterventions(Set.of(), Set.of(),
                Set.of(), Optional.empty(), Optional.of(AUJOURDHUI.minusDays(10))), false, Optional.empty()), new Pagination(1, 20))
                .elements()).extracting(InterventionResumeVue::id).containsExactly(avant.id().valeur());
        assertThat(lecture().lister(new LocataireId(UUID.randomUUID()), new CriteresInterventions(Optional.empty(), periode, false,
                Optional.of(Set.of(premier.valeur()))), new Pagination(1, 20)).total()).isZero();
    }

    @Test
    default void doitLireLInterventionEtSonHistoriqueParRang() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Intervention intervention = consignee(locataire, new PatientRef(UUID.randomUUID()), 0);
        Intervention corrigee = interventions().parId(locataire, intervention.id()).orElseThrow();
        corrigee.corriger(new Correction(Texte.motif("Erreur"),
                Optional.empty(), Optional.of(REFUSEE), Optional.empty()), AUJOURDHUI, modification(corrigee, PHARMACIENNE));
        interventions().enregistrer(corrigee);

        // Act
        InterventionVue vue = lecture().parId(locataire, intervention.id()).orElseThrow();

        // Assert
        assertThat(vue.resume().version()).isEqualTo(1);
        assertThat(vue.resume().entrees()).isEqualTo(2);
        assertThat(vue.resume().consignation().par().sujet()).isEqualTo(PHARMACIENNE.sujet());
        assertThat(vue.historique()).extracting(entree -> entree.nature()).containsExactly("CONSIGNATION", "CORRECTION");
        assertThat(vue.historique().getLast().motif()).contains("Erreur");
        assertThat(vue.historique().getFirst().texte()).contains(RECOMMANDATION.valeur());
        assertThat(lecture().parId(new LocataireId(UUID.randomUUID()), intervention.id())).isEmpty();
    }
}
