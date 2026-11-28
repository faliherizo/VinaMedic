package ca.vinaitsolution.vinamedic.integration.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.proprietes.ProprietesChiffrement;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ContenuIndechiffrable;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.infrastructure.chiffrement.adaptateur.ChiffrementQuarantaineAdaptateur;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Chiffrement du contenu en quarantaine (VM-04, ADR 0042) : AES-256-GCM, vecteur aléatoire, clé dérivée par tenant, tenant et
 * message authentifiés, version de clé en préfixe — un contenu déplacé, altéré ou d'une version inconnue ne se déchiffre pas et
 * le refus porte un code stable.
 */
class ChiffrementQuarantaineAdaptateurTest {

    private static final String CLE = Base64.getEncoder().encodeToString("cle-maitresse-de-test-32-octets!".getBytes());
    private static final String CONTENU = "MSH|^~\\&|GESPHARX\rPID|1||TREJ85041299^^^RAMQ^JHN||Tremblay^Jeanne";
    private final ChiffrementQuarantaineAdaptateur chiffrement = new ChiffrementQuarantaineAdaptateur(
            new ProprietesChiffrement(CLE, CLE));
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
    }

    @Test
    void doitPrefixerLaVersionDeLaCleSansRienLaisserEnClair() {
        // Act
        String chiffre = chiffrement.chiffrer(locataire, message, CONTENU);

        // Assert
        assertThat(chiffre).startsWith("v1:").doesNotContain("MSH", "Tremblay");
    }

    @Test
    void doitChiffrerDifferemmentLeMemeContenu() {
        // Arrange
        String premier = chiffrement.chiffrer(locataire, message, CONTENU);

        // Act
        String second = chiffrement.chiffrer(locataire, message, CONTENU);

        // Assert
        assertThat(second).isNotEqualTo(premier);
    }

    @Test
    void doitRefuserDeDechiffrerPourUnAutreTenant() {
        // Arrange
        String chiffre = chiffrement.chiffrer(locataire, message, CONTENU);
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ContenuIndechiffrable.class).isThrownBy(() -> chiffrement.dechiffrer(autre, message, chiffre))
                .withMessage(ContenuIndechiffrable.CODE);
    }

    @Test
    void doitRefuserDeDechiffrerPourUnAutreMessage() {
        // Arrange
        String chiffre = chiffrement.chiffrer(locataire, message, CONTENU);
        MessageId autre = new MessageId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ContenuIndechiffrable.class).isThrownBy(() -> chiffrement.dechiffrer(locataire, autre, chiffre));
    }

    @ParameterizedTest(name = "« {0} » refusé")
    @ValueSource(strings = {"v2:AAAA", "sans-version", "v1:pas*du*base64", "v1:AAAA"})
    void doitRefuserUnContenuDUneVersionInconnueOuAltere(String conserve) {
        // Act & Assert
        assertThatExceptionOfType(ContenuIndechiffrable.class).isThrownBy(() -> chiffrement.dechiffrer(locataire, message, conserve));
    }
}
