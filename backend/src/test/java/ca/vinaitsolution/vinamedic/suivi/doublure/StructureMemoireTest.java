package ca.vinaitsolution.vinamedic.suivi.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** La doublure de la structure répond comme l'adaptateur (contrat de RepertoireInstallations, VM-14b). */
class StructureMemoireTest {

    private final LocataireId tenant = new LocataireId(UUID.randomUUID());
    private final StructureMemoire structure = new StructureMemoire(tenant);

    @Test
    void doitRetrouverLUniteParSonInstallationEtSonCode() {
        // Arrange
        UniteVue unite = structure.unite("Hôpital de Hull", "Médecine");

        // Act
        var trouvee = structure.unite(tenant, unite.installationId().toString(), unite.code());

        // Assert
        assertThat(trouvee).contains(unite);
        assertThat(structure.installation(tenant, unite.installationId().toString())).isPresent();
    }

    @Test
    void doitTenirLaStructureDUnAutreTenantPourInvisible() {
        // Arrange
        UniteVue unite = structure.unite("Hôpital de Hull", "Médecine");
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act
        var ailleurs = structure.installation(autre, unite.installationId().toString());

        // Assert
        assertThat(ailleurs).isEmpty();
        assertThat(structure.unites(autre)).isEmpty();
        assertThat(structure.unite(autre, unite.installationId().toString(), unite.code())).isEmpty();
    }

    @Test
    void doitTenirUnIdentifiantMalFormePourAucuneInstallation() {
        // Arrange
        structure.unite("Hôpital de Hull", "Médecine");

        // Act
        var illisible = structure.installation(tenant, "illisible");

        // Assert
        assertThat(illisible).isEmpty();
    }
}
