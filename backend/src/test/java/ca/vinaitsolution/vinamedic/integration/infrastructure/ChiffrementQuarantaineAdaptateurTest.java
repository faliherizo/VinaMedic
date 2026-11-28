package ca.vinaitsolution.vinamedic.integration.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.infrastructure.chiffrement.adaptateur.ChiffrementQuarantaineAdaptateur;
import ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes.ProprietesQuarantaine;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Chiffrement du contenu en quarantaine (VM-04, ADR 0042) : AES-256-GCM, vecteur aléatoire, clé dérivée par tenant, tenant et
 * message authentifiés — un contenu déplacé vers un autre tenant ou un autre message ne se déchiffre pas.
 */
class ChiffrementQuarantaineAdaptateurTest {

    private static final String CLE = Base64.getEncoder().encodeToString("cle-maitresse-de-test-32-octets!".getBytes());
    private static final String CONTENU = "MSH|^~\\&|GESPHARX\rPID|1||TREJ85041299^^^RAMQ^JHN||Tremblay^Jeanne";
    private final ChiffrementQuarantaineAdaptateur chiffrement = new ChiffrementQuarantaineAdaptateur(new ProprietesQuarantaine(CLE));
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final MessageId message = new MessageId(UUID.randomUUID());

    @Test
    void doitRetrouverLeContenuChiffre() {
        // Arrange
        String chiffre = chiffrement.chiffrer(locataire, message, CONTENU);

        // Act
        String clair = chiffrement.dechiffrer(locataire, message, chiffre);

        // Assert
        assertThat(clair).isEqualTo(CONTENU);
        assertThat(chiffre).doesNotContain("MSH", "Tremblay");
    }

    @Test
    void doitChiffrerDifferemmentLeMemeContenu() {
        // Act
        String premier = chiffrement.chiffrer(locataire, message, CONTENU);

        // Assert
        assertThat(chiffrement.chiffrer(locataire, message, CONTENU)).isNotEqualTo(premier);
    }

    @Test
    void doitRefuserDeDechiffrerPourUnAutreTenant() {
        // Arrange
        String chiffre = chiffrement.chiffrer(locataire, message, CONTENU);
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> chiffrement.dechiffrer(autre, message, chiffre));
    }

    @Test
    void doitRefuserDeDechiffrerPourUnAutreMessage() {
        // Arrange
        String chiffre = chiffrement.chiffrer(locataire, message, CONTENU);
        MessageId autre = new MessageId(UUID.randomUUID());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> chiffrement.dechiffrer(locataire, autre, chiffre));
    }

    @ParameterizedTest(name = "clé « {0} » refusée")
    @NullSource
    @ValueSource(strings = {"Y291cnRl"})
    void doitExigerUneCleMaitresseDe32Octets(String cle) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesQuarantaine(cle))
                .withMessageContaining("vinamedic.chiffrement.cle-maitresse");
    }
}
