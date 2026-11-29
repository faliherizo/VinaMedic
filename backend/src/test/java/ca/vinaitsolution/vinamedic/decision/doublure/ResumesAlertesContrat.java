package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.ResumesAlertes;
import ca.vinaitsolution.vinamedic.decision.application.vue.ResumeAlertesVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PrioriteAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.brouillon;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Contrat du port publié des résumés d'alertes (VM-09), exécuté contre la doublure et contre l'adaptateur SQL (LSP) : alertes
 * ouvertes seulement, priorité la plus haute (plus petit rang), nouvelles du jour, tenant étanche, identifiants mal formés ignorés.
 */
public interface ResumesAlertesContrat {

    RegleRepository regles();

    AlerteRepository alertes();

    ResumesAlertes port();

    @Test
    default void doitResumerLesAlertesOuvertesDeChaqueUsager() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        alerte(locataire, patient, regle(locataire, "R2"), 2);
        Alerte vue = alerte(locataire, patient, regle(locataire, "R1"), 1);
        vue.marquerVue(modification(vue, REDACTEUR));
        alertes().enregistrer(vue);
        Alerte close = alerte(locataire, patient, regle(locataire, "R0"), 0);
        close.traiter(AUJOURDHUI, modification(close, REDACTEUR));
        alertes().enregistrer(close);
        UUID sansAlerte = UUID.randomUUID();

        // Act
        Map<UUID, ResumeAlertesVue> resumes = port().ouvertes(locataire, Set.of(patient.valeur().toString(), sansAlerte.toString(),
                "pas-un-uuid"), AUJOURDHUI);

        // Assert
        assertThat(resumes).containsOnlyKeys(patient.valeur());
        assertThat(resumes.get(patient.valeur())).isEqualTo(new ResumeAlertesVue(2, 1, "P1", 1));
    }

    @Test
    default void doitNeCompterCommeNouvellesQueCellesDuJourDemande() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        alerte(locataire, patient, regle(locataire, "R1"), 1);

        // Act
        Map<UUID, ResumeAlertesVue> resumes = port().ouvertes(locataire, Set.of(patient.valeur().toString()), AUJOURDHUI.plusDays(1));

        // Assert
        assertThat(resumes.get(patient.valeur()).nouvellesDuJour()).isZero();
    }

    @Test
    default void doitTaireLesAlertesDUnAutreTenantEtUneDemandeVide() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        PatientRef patient = new PatientRef(UUID.randomUUID());
        alerte(locataire, patient, regle(locataire, "R1"), 1);

        // Act
        Map<UUID, ResumeAlertesVue> autreTenant = port().ouvertes(new LocataireId(UUID.randomUUID()),
                Set.of(patient.valeur().toString()), AUJOURDHUI);

        // Assert
        assertThat(autreTenant).isEmpty();
        assertThat(port().ouvertes(locataire, Set.of(), AUJOURDHUI)).isEmpty();
    }

    @Test
    default void doitRefuserPlusDUsagersQueLaBorne() {
        // Arrange
        Set<String> trop = IntStream.rangeClosed(0, ResumesAlertes.BORNE).mapToObj(rang -> UUID.randomUUID().toString())
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatThrownBy(() -> port().ouvertes(new LocataireId(UUID.randomUUID()), trop, AUJOURDHUI))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private RegleDepistage regle(LocataireId locataire, String code) {
        RegleDepistage regle = brouillon(locataire, code, dureeMax(7, AUJOURDHUI));
        regles().ajouter(regle);
        return regle;
    }

    private Alerte alerte(LocataireId locataire, PatientRef patient, RegleDepistage regle, int rang) {
        Alerte alerte = Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), new CleAlerte(locataire, patient,
                regle.id())), new Emission(1, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("P" + rang, rang),
                new Motif("decision.motif.duree-depassee", Map.of("molecule", "MERO")), SUGGESTION), AUJOURDHUI, MAINTENANT);
        alertes().ajouter(alerte);
        return alertes().parId(locataire, alerte.id()).orElseThrow();
    }
}
