package ca.vinaitsolution.vinamedic.rapport.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PrescripteurVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.dimension.adaptateur.DimensionMedecinsAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Valeurs du filtre « medecins » des rapports (VM-18) : libellé « nom (identifiant) », identifiant seul sans nom, liste bornée. */
class DimensionMedecinsTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());

    @Test
    void doitLibellerChaqueMedecinParSonNomEtSonIdentifiant() {
        // Arrange
        List<Integer> limites = new ArrayList<>();
        DimensionMedecinsAdaptateur dimension = new DimensionMedecinsAdaptateur((locataire, limite) -> {
            limites.add(limite);
            return List.of(new PrescripteurVue("1234567", Optional.of("Tremblay, Anne")), new PrescripteurVue("7654321", Optional.empty()));
        });

        // Act
        List<ValeurFiltreVue> valeurs = dimension.valeurs(TENANT, "medecins");

        // Assert
        assertThat(valeurs).containsExactly(new ValeurFiltreVue("1234567", Map.of("fr-CA", "Tremblay, Anne (1234567)")),
                new ValeurFiltreVue("7654321", Map.of("fr-CA", "7654321")));
        assertThat(limites).containsExactly(500);
    }

    @Test
    void doitServirLeFiltreDesMedecins() {
        // Arrange
        DimensionMedecinsAdaptateur dimension = new DimensionMedecinsAdaptateur((locataire, limite) -> List.of());

        // Act
        Set<String> dimensions = dimension.dimensions();

        // Assert
        assertThat(dimensions).containsExactly("medecins");
    }
}
