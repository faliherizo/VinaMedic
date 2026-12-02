package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.application.port.StatistiquesAlertes;
import ca.vinaitsolution.vinamedic.decision.application.vue.CompteAlertesVue;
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
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.REDACTEUR;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.brouillon;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.dureeMax;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.modification;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** Port publié des comptes d'alertes (VM-15) contre l'adaptateur SQL et PostgreSQL réel (RLS forcée) : par règle × état, période, filtre. */
class StatistiquesAlertesAdaptateurTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    @Autowired
    private StatistiquesAlertes port;

    @BeforeEach
    void emettreTroisAlertesSurDeuxRegles() {
        RegleDepistage duree = regle("DUREE");
        RegleDepistage dose = regle("DOSE");
        alerte(duree);
        Alerte vue = alerte(duree);
        vue.marquerVue(modification(vue, REDACTEUR));
        alertes.enregistrer(vue);
        alerte(dose);
    }

    @Test
    void doitCompterLesAlertesParRegleEtParEtat() {
        // Act
        List<CompteAlertesVue> comptes = port.compter(locataire, AUJOURDHUI, AUJOURDHUI, Set.of());

        // Assert
        assertThat(comptes).extracting(CompteAlertesVue::regle, CompteAlertesVue::etat, CompteAlertesVue::nombre)
                .containsExactly(tuple("DOSE", "NOUVELLE", 1L), tuple("DUREE", "NOUVELLE", 1L), tuple("DUREE", "VUE", 1L));
        assertThat(comptes.getFirst().libelles()).containsEntry("fr-CA", "Durée de traitement").doesNotContainKey("en-CA");
    }

    @Test
    void doitNeRetenirQueLesReglesDemandees() {
        // Act
        List<CompteAlertesVue> comptes = port.compter(locataire, AUJOURDHUI, AUJOURDHUI, Set.of("DOSE"));

        // Assert
        assertThat(comptes).extracting(CompteAlertesVue::regle).containsExactly("DOSE");
    }

    @Test
    void doitNeRetenirQueLesAlertesNouvellesDansLaPeriode() {
        // Act
        List<CompteAlertesVue> comptes = port.compter(locataire, AUJOURDHUI.plusDays(1), LocalDate.parse("2026-12-31"), Set.of());

        // Assert
        assertThat(comptes).isEmpty();
    }

    @Test
    void doitTaireLesAlertesDUnAutreTenant() {
        // Act
        List<CompteAlertesVue> comptes = port.compter(new LocataireId(UUID.randomUUID()), AUJOURDHUI, AUJOURDHUI, Set.of());

        // Assert
        assertThat(comptes).isEmpty();
    }

    private RegleDepistage regle(String code) {
        RegleDepistage regle = brouillon(locataire, code, dureeMax(7, AUJOURDHUI));
        regles.ajouter(regle);
        return regle;
    }

    private Alerte alerte(RegleDepistage regle) {
        Alerte alerte = Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), new CleAlerte(locataire,
                new PatientRef(UUID.randomUUID()), regle.id())), new Emission(1, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("P1", 1),
                new Motif("decision.motif.duree-depassee", Map.of("molecule", "MERO")), SUGGESTION), AUJOURDHUI, MAINTENANT);
        alertes.ajouter(alerte);
        return alertes.parId(locataire, alerte.id()).orElseThrow();
    }
}
