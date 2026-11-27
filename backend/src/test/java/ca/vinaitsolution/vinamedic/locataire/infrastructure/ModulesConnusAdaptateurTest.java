package ca.vinaitsolution.vinamedic.locataire.infrastructure;

import ca.vinaitsolution.vinamedic.commun.infrastructure.securite.CatalogueModules;
import ca.vinaitsolution.vinamedic.locataire.domaine.politique.PolitiqueActivationModules;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinamedic.locataire.infrastructure.modules.adaptateur.ModulesConnusAdaptateur;
import ca.vinaitsolution.vinamedic.locataire.infrastructure.persistance.mappeur.ListeModulesMappeur;
import ca.vinaitsolution.vinamedic.locataire.infrastructure.proprietes.ProprietesModules;
import ca.vinaitsolution.vinamedic.organisation.infrastructure.securite.ReglesAccesOrganisation;
import ca.vinaitsolution.vinamedic.patient.infrastructure.securite.ReglesAccesPatient;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Politique d'activation construite du catalogue du code et de la configuration ; configuration erronée refusée au démarrage. */
class ModulesConnusAdaptateurTest {

    private static final CatalogueModules CATALOGUE = new CatalogueModules(List.of(new ReglesAccesPatient(), new ReglesAccesOrganisation()));

    @Test
    void doitComposerLaPolitiqueDuCatalogueEtDeLaConfiguration() {
        // Act
        PolitiqueActivationModules politique = new ModulesConnusAdaptateur(CATALOGUE, new ProprietesModules(List.of("patient"),
                Map.of("organisation", List.of("patient")))).politique();

        // Assert
        assertThat(politique.connus()).containsExactlyInAnyOrder(new CodeModule("patient"), new CodeModule("organisation"));
        assertThat(politique.estSocle(new CodeModule("patient"))).isTrue();
        assertThat(politique.dependancesDe(new CodeModule("organisation"))).containsExactly(new CodeModule("patient"));
    }

    @Test
    void doitRefuserUnModuleInconnuDansLaConfiguration() {
        // Arrange
        ProprietesModules proprietes = new ProprietesModules(List.of("inexistant"), null);

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ModulesConnusAdaptateur(CATALOGUE, proprietes)).withMessageContaining("inexistant");
    }

    @Test
    void doitConvertirLaListeStockeeEtAppliquerLesValeursParDefaut() {
        // Act
        Set<String> codes = ListeModulesMappeur.codes("alerte,eclosion");

        // Assert
        assertThat(codes).containsExactlyInAnyOrder("alerte", "eclosion");
        assertThat(ListeModulesMappeur.codes("")).isEmpty();
        assertThat(ListeModulesMappeur.liste(List.of("eclosion", "alerte"))).isEqualTo("alerte,eclosion");
        assertThat(new ProprietesModules(null, null)).isEqualTo(new ProprietesModules(List.of(), Map.of()));
    }
}
