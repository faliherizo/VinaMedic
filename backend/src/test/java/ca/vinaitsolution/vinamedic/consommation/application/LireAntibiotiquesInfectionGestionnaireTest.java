package ca.vinaitsolution.vinamedic.consommation.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.consommation.application.requete.LireAntibiotiquesInfectionRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.LireAntibiotiquesInfectionGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.vue.AntibiotiquesInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.MoleculeFenetreVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.doublure.SourcesConsommationMemoire;
import ca.vinaitsolution.vinamedic.consommation.doublure.SourcesDepassees;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.PatientsConnus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.P1;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.TENANT;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.administrer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Antibiotiques d'un usager avant et pendant l'épisode infectieux (EF-26, CA-6, CA-7). */
class LireAntibiotiquesInfectionGestionnaireTest {

    private static final FenetreInfectionVue FENETRE = new FenetreInfectionVue(LocalDate.of(2026, 7, 6), 5, 3);

    private final SourcesConsommationMemoire sources = SourcesApplication.sources();
    private final PatientsConnus patients = new PatientsConnus(Set.of(P1.toString()));

    private LireAntibiotiquesInfectionGestionnaire gestionnaire() {
        return new LireAntibiotiquesInfectionGestionnaire(patients, sources, sources, SourcesApplication.conversions());
    }

    @Test
    void doitRendreLesMoleculesDeChaqueFenetre() {
        // Arrange
        administrer(sources, P1, "PIP-TAZO 4", "2026-07-02T08:00");
        administrer(sources, P1, "PIP-TAZO 4", "2026-07-02T16:00");
        administrer(sources, P1, "CEFTRI 2", "2026-07-06T08:00");
        administrer(sources, P1, "CEFTRI 2", "2026-07-09T08:00");

        // Act
        Optional<AntibiotiquesInfectionVue> vue = gestionnaire().traiter(new LireAntibiotiquesInfectionRequete(TENANT,
                P1.toString(), FENETRE));

        // Assert
        assertThat(vue).hasValueSatisfying(antibiotiques -> {
            assertThat(antibiotiques.avant().du()).isEqualTo(LocalDate.of(2026, 7, 1));
            assertThat(antibiotiques.avant().au()).isEqualTo(LocalDate.of(2026, 7, 5));
            assertThat(antibiotiques.avant().lot()).isEqualTo(1);
            assertThat(antibiotiques.avant().molecules()).singleElement().satisfies(molecule -> {
                assertThat(molecule.molecule().code()).isEqualTo("PIP-TAZO");
                assertThat(molecule.molecule().abreviation()).contains("P/T");
                assertThat(molecule.administrations()).isEqualTo(2);
                assertThat(molecule.ddd()).contains(new BigDecimal("0.57"));
                assertThat(molecule.voies()).containsExactly("IV");
            });
            assertThat(antibiotiques.pendant().au()).isEqualTo(LocalDate.of(2026, 7, 8));
            assertThat(antibiotiques.pendant().molecules()).extracting(MoleculeFenetreVue::jours).containsExactly(1L);
            assertThat(antibiotiques.joursAvant()).isEqualTo(5);
            assertThat(antibiotiques.joursPendant()).isEqualTo(3);
            assertThat(antibiotiques.episodeLe()).isEqualTo(LocalDate.of(2026, 7, 6));
        });
    }

    @Test
    void doitTenirPourInconnuLUsagerAbsentDuTenant() {
        // Arrange
        LireAntibiotiquesInfectionRequete requete = new LireAntibiotiquesInfectionRequete(TENANT,
                "00000000-0000-4000-8000-000000000999", FENETRE);

        // Act
        Optional<AntibiotiquesInfectionVue> vue = gestionnaire().traiter(requete);

        // Assert
        assertThat(vue).isEmpty();
    }

    @Test
    void doitRefuserDesFenetresHorsBornesAvantToutAutreControle() {
        // Arrange
        LireAntibiotiquesInfectionRequete requete = new LireAntibiotiquesInfectionRequete(TENANT, "inconnu",
                new FenetreInfectionVue(LocalDate.of(2026, 7, 6), 0, 366));

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire().traiter(requete)).isInstanceOfSatisfying(ValidationEchouee.class,
                erreur -> assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("joursAvant", "joursPendant"));
    }

    @Test
    void doitRefuserUnUsagerAuxAdministrationsTropNombreuses() {
        // Arrange
        LireAntibiotiquesInfectionGestionnaire gestionnaire = new LireAntibiotiquesInfectionGestionnaire(patients, sources,
                new SourcesDepassees(), SourcesApplication.conversions());

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(new LireAntibiotiquesInfectionRequete(TENANT, P1.toString(), FENETRE)))
                .isInstanceOf(VolumeDepasse.class);
    }
}
