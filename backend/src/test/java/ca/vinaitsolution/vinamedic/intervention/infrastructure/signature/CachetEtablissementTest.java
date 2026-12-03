package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CertificatVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.CertificatInvalide;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur.ScellementCertificatAdaptateur;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Cachet de l'établissement (VM-13d, ADR 0061) : magasin lu du coffre, scellement RSA ou EC par le certificat courant et valide,
 * vérification par le certificat déclaré de l'identifiant (retiré compris), refus d'un certificat hors de sa période ou absent.
 */
class CachetEtablissementTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final LocataireId LOCATAIRE = new LocataireId(TENANT);
    private static final String FORME = "note|1|pharmacienne|2026-12-02T15:00:00Z|Texte";

    @TempDir
    static Path dossier;

    private static CertificatsEssai.Certificat rsa;
    private static CertificatsEssai.Certificat ec;
    private static CertificatsEssai.Certificat expire;
    private static CertificatsEssai.Certificat futur;

    @BeforeAll
    static void generer() {
        rsa = CertificatsEssai.generer(dossier, "RSA", "-1d", 30);
        ec = CertificatsEssai.generer(dossier, "EC", "-1d", 30);
        expire = CertificatsEssai.generer(dossier, "EC", "-10d", 2);
        futur = CertificatsEssai.generer(dossier, "EC", "+5d", 30);
    }

    private static ScellementCertificatAdaptateur cachet(String coffre) {
        return new ScellementCertificatAdaptateur(MagasinCertificats.lire(coffre), new HorlogeReglable(Instant.now()));
    }

    @Test
    void doitScellerParLeCertificatRsaEtVerifierLeScelle() {
        // Arrange
        ScellementCertificatAdaptateur cachet = cachet(rsa.coffre(TENANT));

        // Act
        Scelle scelle = cachet.sceller(LOCATAIRE, FORME);

        // Assert
        assertThat(scelle.algorithme()).isEqualTo("SHA256withRSA");
        assertThat(scelle.cle()).hasSize(32);
        assertThat(cachet.estIntegre(LOCATAIRE, FORME, scelle)).isTrue();
        assertThat(cachet.estIntegre(LOCATAIRE, FORME + " modifié", scelle)).isFalse();
        assertThat(cachet.estIntegre(new LocataireId(UUID.randomUUID()), FORME, scelle)).isFalse();
    }

    @Test
    void doitScellerParUneCleEllipitiqueEnEcdsa() {
        // Arrange
        ScellementCertificatAdaptateur cachet = cachet(ec.coffre(TENANT));

        // Act
        Scelle scelle = cachet.sceller(LOCATAIRE, FORME);

        // Assert
        assertThat(scelle.algorithme()).isEqualTo("SHA256withECDSA");
        assertThat(cachet.estIntegre(LOCATAIRE, FORME, scelle)).isTrue();
    }

    @Test
    void doitRefuserUnSceauAlteréOuUnAlgorithmeQuiNeCorrespondPasALaCle() {
        // Arrange
        ScellementCertificatAdaptateur cachet = cachet(ec.coffre(TENANT));
        Scelle scelle = cachet.sceller(LOCATAIRE, FORME);

        // Act
        boolean autreAlgorithme = cachet.estIntegre(LOCATAIRE, FORME, new Scelle(scelle.empreinte(), scelle.sceau(), "SHA256withRSA",
                scelle.cle()));

        // Assert
        assertThat(autreAlgorithme).isFalse();
        assertThat(cachet.estIntegre(LOCATAIRE, FORME, new Scelle(scelle.empreinte(), "pas du base64 !", scelle.algorithme(), scelle.cle())))
                .isFalse();
        assertThat(cachet.estIntegre(LOCATAIRE, FORME, new Scelle(scelle.empreinte(), "AAAA", scelle.algorithme(), scelle.cle()))).isFalse();
    }

    @Test
    void doitVerifierParUnCertificatRetireApresRotation() {
        // Arrange
        Scelle ancien = cachet(rsa.coffre(TENANT)).sceller(LOCATAIRE, FORME);
        ScellementCertificatAdaptateur apresRotation = cachet(ec.coffre(TENANT, rsa.der()));

        // Act
        boolean estIntegre = apresRotation.estIntegre(LOCATAIRE, FORME, ancien);

        // Assert
        assertThat(estIntegre).isTrue();
        assertThat(apresRotation.sceller(LOCATAIRE, FORME).algorithme()).isEqualTo("SHA256withECDSA");
    }

    @Test
    void doitRefuserDeScellerParUnCertificatExpire() {
        // Arrange
        ScellementCertificatAdaptateur cachet = cachet(expire.coffre(TENANT));

        // Act & Assert
        assertThatThrownBy(() -> cachet.sceller(LOCATAIRE, FORME)).isInstanceOf(CertificatInvalide.class)
                .hasMessage(CertificatInvalide.CODE);
    }

    @Test
    void doitRefuserDeScellerParUnCertificatPasEncoreValide() {
        // Arrange
        ScellementCertificatAdaptateur cachet = cachet(futur.coffre(TENANT));

        // Act & Assert
        assertThatThrownBy(() -> cachet.sceller(LOCATAIRE, FORME)).isInstanceOf(CertificatInvalide.class);
    }

    @Test
    void doitRefuserDeScellerPourUnTenantSansCertificat() {
        // Arrange
        ScellementCertificatAdaptateur cachet = cachet("");

        // Act & Assert
        assertThatThrownBy(() -> cachet.sceller(LOCATAIRE, FORME)).isInstanceOf(CertificatInvalide.class);
    }

    @Test
    void doitDecrireLeCertificatCourantSansSaCle() {
        // Act
        Optional<CertificatVue> courant = cachet(ec.coffre(TENANT)).courant(LOCATAIRE);

        // Assert
        assertThat(courant).hasValueSatisfying(vue -> {
            assertThat(vue.sujet()).contains("CN=CISSS de la Cote-Nord");
            assertThat(vue.emetteur()).isEqualTo(vue.sujet());
            assertThat(vue.valideAu()).isAfter(vue.valideDu());
            assertThat(vue.empreinte()).hasSize(32);
        });
        assertThat(cachet("").courant(LOCATAIRE)).isEmpty();
    }

    @Test
    void doitTaireLaCleDansLaDescriptionDuCertificatCourant() {
        // Arrange
        MagasinCertificats magasin = MagasinCertificats.lire(ec.coffre(TENANT));

        // Act
        String texte = magasin.courant(LOCATAIRE).orElseThrow().toString();

        // Assert
        assertThat(texte).startsWith("Courant[").doesNotContain("PRIVATE", "EC Private");
    }

    /** Magasins illisibles, fournis après la génération des certificats (@BeforeAll). */
    static Stream<Arguments> magasinsIllisibles() {
        return Stream.of(
                Arguments.of("pkcs12 illisible", "{\"" + TENANT + "\": {\"pkcs12\": \"AAAA\", \"motDePasse\": \"x\"}}"),
                Arguments.of("mot de passe faux", ec.coffre(TENANT).replace(CertificatsEssai.MOT_DE_PASSE, "faux")),
                Arguments.of("certificat retiré illisible", ec.coffre(TENANT, "AAAA")),
                Arguments.of("aucune clé", "{\"" + TENANT + "\": {\"pkcs12\": \"" + CertificatsEssai.sansCle(dossier, ec)
                        + "\", \"motDePasse\": \"" + CertificatsEssai.MOT_DE_PASSE + "\"}}"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("magasinsIllisibles")
    void doitArreterLeDemarrageSurUnMagasinIllisible(String cas, String coffre) {
        // Act & Assert
        assertThatIllegalStateException().as(cas).isThrownBy(() -> MagasinCertificats.lire(coffre));
    }
}
