package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.StatistiquesInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CompteInterventionsVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.ACCEPTEE;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.MEDECIN;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.modification;
import static ca.vinaitsolution.vinamedic.intervention.doublure.InterventionFabrique.suivi;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Port publié des comptes d'interventions (VM-15) contre l'adaptateur SQL et PostgreSQL réel (RLS forcée) : par type et résultat
 * courant, libellés des catalogues désignés, période, filtre de types.
 */
class StatistiquesInterventionsAdaptateurTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private InterventionRepository interventions;

    @Autowired
    private StatistiquesInterventions port;

    @BeforeEach
    void consignerTroisDesescaladesDontUneAcceptee() {
        new DonneesInterventionEssai(proprietaire(), locataire.valeur()).catalogues();
        interventions.ajouter(InterventionFabrique.consignee(locataire));
        interventions.ajouter(InterventionFabrique.consignee(locataire));
        Intervention acceptee = InterventionFabrique.consignee(locataire);
        interventions.ajouter(acceptee);
        Intervention chargee = interventions.parId(locataire, acceptee.id()).orElseThrow();
        chargee.suivre(suivi(AUJOURDHUI, ACCEPTEE), AUJOURDHUI, modification(chargee, MEDECIN));
        interventions.enregistrer(chargee);
    }

    @Test
    void doitCompterParTypeEtResultatLesSansResultatEnDernier() {
        // Act
        List<CompteInterventionsVue> comptes = port.compter(locataire, AUJOURDHUI, AUJOURDHUI, Set.of());

        // Assert
        assertThat(comptes).extracting(compte -> compte.type().code(), compte -> compte.resultat().map(ValeurInterventionVue::code),
                CompteInterventionsVue::nombre).containsExactly(tuple("DESESCALADE", Optional.of("ACCEPTEE"), 1L),
                tuple("DESESCALADE", Optional.empty(), 2L));
        assertThat(comptes.getFirst().type().libelles()).containsEntry("fr-CA", "Désescalade");
        assertThat(comptes.getFirst().resultat()).hasValueSatisfying(resultat ->
                assertThat(resultat.libelles()).containsEntry("fr-CA", "Acceptée"));
    }

    @Test
    void doitNeRetenirQueLesTypesDemandes() {
        // Act
        List<CompteInterventionsVue> comptes = port.compter(locataire, AUJOURDHUI, AUJOURDHUI, Set.of("ARRET"));

        // Assert
        assertThat(comptes).isEmpty();
    }

    @Test
    void doitNeRetenirQueLesInterventionsDeLaPeriode() {
        // Act
        List<CompteInterventionsVue> comptes = port.compter(locataire, AUJOURDHUI.minusDays(30), AUJOURDHUI.minusDays(1), Set.of());

        // Assert
        assertThat(comptes).isEmpty();
    }

    @Test
    void doitTaireLesInterventionsDUnAutreTenant() {
        // Act
        List<CompteInterventionsVue> comptes = port.compter(new LocataireId(UUID.randomUUID()), AUJOURDHUI, AUJOURDHUI, Set.of());

        // Assert
        assertThat(comptes).isEmpty();
    }
}
