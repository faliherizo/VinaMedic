package ca.vinaitsolution.vinamedic.consommation.application;

import ca.vinaitsolution.vinamedic.consommation.application.requete.LireDimensionsConsommationRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.LireDimensionsConsommationGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.vue.DimensionsConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.MoleculeConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.doublure.SourcesConsommationMemoire;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.H1;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.TENANT;
import static ca.vinaitsolution.vinamedic.consommation.application.SourcesApplication.UNITE_A;
import static org.assertj.core.api.Assertions.assertThat;

/** Valeurs proposées aux filtres : données du tenant seulement (ADR 0005). */
class LireDimensionsConsommationGestionnaireTest {

    @Test
    void doitProposerLaStructureLesMoleculesLeursClassesEtLeursVoies() {
        // Arrange
        SourcesConsommationMemoire sources = SourcesApplication.sources();
        sources.antimicrobien(TENANT, new AntimicrobienDddVue("AMOX", null, Map.of("fr-CA", "Amoxicilline"), null, null,
                List.of(new DddVue("PO", BigDecimal.ONE, "G", LocalDate.of(2020, 1, 1)),
                        new DddVue("IV", new BigDecimal("3"), "G", LocalDate.of(2020, 1, 1)))));

        // Act
        DimensionsConsommationVue vue = new LireDimensionsConsommationGestionnaire(sources, sources)
                .traiter(new LireDimensionsConsommationRequete(TENANT));

        // Assert
        assertThat(vue.installations()).singleElement().satisfies(installation -> {
            assertThat(installation.id()).isEqualTo(H1);
            assertThat(installation.code()).isEqualTo("H1");
            assertThat(installation.nom()).isEqualTo("Hôpital 1");
            assertThat(installation.unites()).extracting(LieuConsommationVue::code)
                    .containsExactly(Optional.of("A"), Optional.of("B"));
            assertThat(installation.unites().getFirst()).isEqualTo(new LieuConsommationVue(UNITE_A, Optional.of("A"),
                    Optional.of("Unité A")));
        });
        assertThat(vue.molecules()).extracting(MoleculeConsommationVue::code).containsExactly("AMOX", "CEFTRI", "PIP-TAZO");
        assertThat(vue.molecules().getFirst().abreviation()).isEmpty();
        assertThat(vue.classesAtc()).containsExactly("J01CR", "J01DD");
        assertThat(vue.voies()).containsExactly("IV", "PO");
    }
}
