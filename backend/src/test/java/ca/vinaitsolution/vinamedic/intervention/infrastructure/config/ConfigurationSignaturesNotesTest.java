package ca.vinaitsolution.vinamedic.intervention.infrastructure.config;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesCertificatsNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.proprietes.ProprietesSignatureNotes;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementEd25519Adaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Signature des notes hors développement (ADR 0054, ADR 0061) : le sceau de la plateforme exige la clé du coffre en production ; le
 * coffre des certificats est vide par défaut et ne se montre jamais dans une trace.
 */
class ConfigurationSignaturesNotesTest {

    private static final String CLE = "MC4CAQAwBQYDK2VwBCIEIP7EtOVbNzLS8iYjw8ZtmU3eq3XH+iq/FsunAnkjXeQH";

    private final ConfigurationSignaturesNotes configuration = new ConfigurationSignaturesNotes();
    private final MockEnvironment production = new MockEnvironment();

    @Test
    void doitScellerParLaCleDuCoffreEnProduction() {
        // Act
        ScellementEd25519Adaptateur plateforme = configuration.scellementPlateforme(new ProprietesSignatureNotes(CLE, List.of()), production);

        // Assert
        assertThat(plateforme.sceller("forme").algorithme()).isEqualTo(ScellementEd25519Adaptateur.ALGORITHME);
    }

    @Test
    void doitRefuserDeDemarrerEnProductionSansCleDuCoffre() {
        // Arrange
        ProprietesSignatureNotes sansCle = new ProprietesSignatureNotes("", List.of());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> configuration.scellementPlateforme(sansCle, production));
    }

    @Test
    void doitTaireLeCoffreDesCertificatsEtLeTenirVideParDefaut() {
        // Act
        ProprietesCertificatsNotes proprietes = new ProprietesCertificatsNotes(null);

        // Assert
        assertThat(proprietes.certificats()).isEmpty();
        assertThat(new ProprietesCertificatsNotes("{\"secret\": 1}")).hasToString("ProprietesCertificatsNotes[***]");
        assertThat(configuration.magasinCertificats(proprietes).courant(new LocataireId(UUID.randomUUID()))).isEmpty();
    }
}
