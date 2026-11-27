package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import ca.vinaitsolution.vinamedic.integration.infrastructure.proprietes.ProprietesMllp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.util.unit.DataSize;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Configuration des écouteurs (ST-15 règle 2) : valeurs par défaut, et toute incohérence empêche le démarrage avec un message explicite. */
class ProprietesMllpTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final List<String> RESEAU = List.of("10.0.0.0/8");
    private static final ProprietesMllp.Tls CLAIR = new ProprietesMllp.Tls(false, null, null, null, null, null);

    @Test
    void doitAppliquerLesValeursParDefautSansAucunEcouteur() {
        // Act
        ProprietesMllp proprietes = ProprietesMllp.de(null);

        // Assert
        assertThat(proprietes).isEqualTo(new ProprietesMllp(List.of(), DataSize.ofMegabytes(1), Duration.ofMinutes(10), 4,
                Duration.ofSeconds(10), new ProprietesMllp.Delais(Duration.ofSeconds(10), Duration.ofSeconds(30))));
    }

    @Test
    void doitAppliquerLeJeuDeCaracteresParDefautDUnEcouteur() {
        // Act
        ProprietesMllp.Ecouteur ecouteur = new ProprietesMllp.Ecouteur(2575, TENANT, "HL7-HULL", CLAIR, RESEAU, " ");

        // Assert
        assertThat(ecouteur.jeuCaracteres()).isEqualTo("ISO-8859-1");
        assertThat(CLAIR.mutuel()).isFalse();
    }

    @Test
    void doitRefuserDeuxEcouteursSurLeMemePort() {
        // Arrange
        List<ProprietesMllp.Ecouteur> ecouteurs = List.of(new ProprietesMllp.Ecouteur(2575, TENANT, "A", CLAIR, RESEAU, null),
                new ProprietesMllp.Ecouteur(2575, TENANT, "B", CLAIR, RESEAU, null));

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> ProprietesMllp.de(ecouteurs))
                .withMessageContaining("port 2575");
    }

    @Test
    void doitAdmettrePlusieursPortsEphemeres() {
        // Arrange
        List<ProprietesMllp.Ecouteur> ecouteurs = List.of(new ProprietesMllp.Ecouteur(0, TENANT, "A", CLAIR, RESEAU, null),
                new ProprietesMllp.Ecouteur(0, TENANT, "B", CLAIR, RESEAU, null));

        // Act
        ProprietesMllp proprietes = ProprietesMllp.de(ecouteurs);

        // Assert
        assertThat(proprietes.ecouteurs()).hasSize(2);
    }

    @Test
    void doitExigerUnTenantPourChaqueEcouteur() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Ecouteur(2575, null, "A", CLAIR, RESEAU, null))
                .withMessageContaining("tenant");
    }

    @Test
    void doitExigerUnConnecteurPourChaqueEcouteur() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Ecouteur(2575, TENANT, " ", CLAIR, RESEAU, null))
                .withMessageContaining("connecteur");
    }

    @Test
    void doitRefuserUnConnecteurAbsent() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Ecouteur(2575, TENANT, null, CLAIR, RESEAU, null));
    }

    @Test
    void doitExigerUneSectionTlsExplicite() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Ecouteur(2575, TENANT, "A", null, RESEAU, null))
                .withMessageContaining("tls.magasin-cles");
    }

    @Test
    void doitRefuserUnEcouteurEnClairSansAdressesAutorisees() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Ecouteur(2575, TENANT, "A", CLAIR, null, null))
                .withMessageContaining("adresses autorisées");
    }

    @Test
    void doitExigerUnMagasinDeClesPourTls() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Tls(null, " ", null, null, null, null))
                .withMessageContaining("tls.magasin-cles");
    }

    @Test
    void doitExigerUnMagasinDeClesNonNulPourTls() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Tls(true, null, null, null, null, null));
    }

    @Test
    void doitExigerUnMagasinDeConfiancePourLAuthentificationMutuelle() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Tls(true, "cles.p12", null, true, " ", null))
                .withMessageContaining("tls.magasin-confiance");
    }

    @Test
    void doitExigerUnMagasinDeConfianceNonNulPourLAuthentificationMutuelle() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Tls(true, "cles.p12", null, true, null, null));
    }

    @Test
    void doitMasquerLesMotsDePasseDesMagasins() {
        // Arrange
        ProprietesMllp.Tls tls = new ProprietesMllp.Tls(true, "cles.p12", "secret-cles", true, "confiance.p12", "secret-confiance");

        // Act
        String texte = tls.toString();

        // Assert
        assertThat(texte).doesNotContain("secret").contains("cles.p12", "confiance.p12");
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"KLINGON-8", "UTF 8"})
    void doitRefuserUnJeuDeCaracteresInconnu(String jeu) {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Ecouteur(2575, TENANT, "A", CLAIR, RESEAU, jeu))
                .withMessageContaining("jeu de caractères inconnu");
    }

    @Test
    void doitRefuserUneTailleMaximaleNulle() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp(List.of(), DataSize.ofBytes(0), null, null, null, null))
                .withMessageContaining("taille-maximale");
    }

    @Test
    void doitRefuserUneInactiviteNulle() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp(List.of(), null, Duration.ZERO, null, null, null))
                .withMessageContaining("inactivite");
    }

    @Test
    void doitRefuserAucuneConnexionPermise() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp(List.of(), null, null, 0, null, null))
                .withMessageContaining("connexions-maximales");
    }

    @Test
    void doitRefuserUnDelaiDArretNul() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp(List.of(), null, null, null, Duration.ZERO, null))
                .withMessageContaining("delai-arret");
    }

    @Test
    void doitRefuserUnDelaiDePoigneeDeMainNul() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Delais(Duration.ZERO, null))
                .withMessageContaining("poignee-de-main");
    }

    @Test
    void doitRefuserUnDelaiDeTrameNul() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new ProprietesMllp.Delais(null, Duration.ZERO))
                .withMessageContaining("delais.trame");
    }
}
