package ca.vinaitsolution.vinamedic.integration.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.CodeConnecteurDejaUtilise;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurDejaActif;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurDesactive;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ConnecteurIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.EvenementNonPrisEnCharge;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.FusionAValider;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.IdentifiantAbsent;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.IdentiteAmbigue;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.UniteInconnue;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.DefinitionConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.NomConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ParametresConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Invariants du connecteur et de la trace des messages (ST-01, règles 1, 2, 6 et CA-8). */
class ConnecteurDomaineTest {

    private static final UUID INSTALLATION = UUID.randomUUID();
    private final Connecteur connecteur = IntegrationFabrique.connecteur(new LocataireId(UUID.randomUUID()), "CLINIBASE-HULL",
            INSTALLATION);

    @Test
    void doitNaitreActifEtAccepterLesMessages() {
        // Act & Assert
        assertThatNoException().isThrownBy(connecteur::exigerActif);
    }

    @Test
    void doitRefuserLesMessagesUneFoisDesactive() {
        // Arrange
        connecteur.desactiver();

        // Act & Assert
        assertThatExceptionOfType(ConnecteurDesactive.class).isThrownBy(connecteur::exigerActif);
    }

    @Test
    void doitRefuserUneSecondeDesactivation() {
        // Arrange
        connecteur.desactiver();

        // Act & Assert
        assertThatExceptionOfType(ConnecteurDesactive.class).isThrownBy(connecteur::desactiver);
    }

    @Test
    void doitSeReactiver() {
        // Arrange
        connecteur.desactiver();

        // Act
        connecteur.reactiver();

        // Assert
        assertThat(connecteur.estActif()).isTrue();
    }

    @Test
    void doitRefuserDeReactiverUnConnecteurActif() {
        // Act & Assert
        assertThatExceptionOfType(ConnecteurDejaActif.class).isThrownBy(connecteur::reactiver);
    }

    @Test
    void doitTenirPourDefinitifUnMessageTraiteOuSansEffet() {
        // Act
        boolean definitif = IntegrationFabrique.message(connecteur, "M1", StatutMessage.SANS_EFFET).estDefinitif();

        // Assert
        assertThat(definitif).isTrue();
    }

    @Test
    void doitPermettreLeRetraitementDUnMessageEnException() {
        // Act
        boolean definitif = IntegrationFabrique.message(connecteur, "M1", StatutMessage.EXCEPTION).estDefinitif();

        // Assert
        assertThat(definitif).isFalse();
    }

    @ParameterizedTest
    @MethodSource("codesHl7")
    void doitAssocierLesCodesHl7AuxTypesDuTenant(String codeHl7, Optional<String> attendu) {
        // Act
        Optional<String> type = connecteur.parametres().typeDe(codeHl7);

        // Assert
        assertThat(type).isEqualTo(attendu);
    }

    static Stream<Arguments> codesHl7() {
        return Stream.of(Arguments.of("MR", Optional.of("DOSSIER")), Arguments.of("JHN", Optional.of("NAM")),
                Arguments.of("PI", Optional.empty()));
    }

    @Test
    void doitIgnorerLeProvincialQuandLeTenantNeLeConfigurePas() {
        // Arrange
        ParametresConnecteur parametres = new ParametresConnecteur("CLINIBASE", INSTALLATION, "DOSSIER", Optional.empty());

        // Act
        Optional<String> type = parametres.typeDe("JHN");

        // Assert
        assertThat(type).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("parametresInvalides")
    void doitRefuserDesParametresInvalides(String systeme, String dossier, Optional<String> provincial, ErreurChamp attendue) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new ParametresConnecteur(systeme, INSTALLATION, dossier, provincial))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST).containsExactly(attendue);
    }

    static Stream<Arguments> parametresInvalides() {
        ErreurChamp systeme = new ErreurChamp("systemeSource", "integration.connecteur.systeme-invalide");
        ErreurChamp dossier = new ErreurChamp("typeDossier", "integration.connecteur.type-invalide");
        ErreurChamp provincial = new ErreurChamp("typeProvincial", "integration.connecteur.type-invalide");
        return Stream.of(
                Arguments.of(null, "DOSSIER", Optional.empty(), systeme),
                Arguments.of("clinibase", "DOSSIER", Optional.empty(), systeme),
                Arguments.of("CLINIBASE", null, Optional.empty(), dossier),
                Arguments.of("CLINIBASE", "dossier", Optional.empty(), dossier),
                Arguments.of("CLINIBASE", "DOSSIER", Optional.of("nam"), provincial));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"clinibase", "-CLINIBASE", "C123456789012345678901234567890"})
    void doitRefuserUnCodeDeConnecteurInvalide(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeConnecteur(code))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("code", "integration.connecteur.code-invalide"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" A ", "N12345678901234567890123456789012345678901234567890123456789012345678901234567890123456789012345678901"})
    void doitRefuserUnNomDeConnecteurInvalide(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomConnecteur(nom))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("nom", "integration.connecteur.nom-invalide"));
    }

    @Test
    void doitEpurerLeNomDuConnecteur() {
        // Act
        NomConnecteur nom = new NomConnecteur("  Clinibase Hull ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Clinibase Hull");
    }

    @ParameterizedTest
    @MethodSource("constructionsIncompletes")
    void doitExigerChaqueElement(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> constructionsIncompletes() {
        Connecteur connecteur = IntegrationFabrique.connecteur(new LocataireId(UUID.randomUUID()), "C1", INSTALLATION);
        MessageEntrant.Reception reception = new MessageEntrant.Reception("M1", "A01", StatutMessage.TRAITE, Optional.empty(),
                Instant.EPOCH);
        MessageId message = new MessageId(UUID.randomUUID());
        Connecteur.Etat etat = new Connecteur.Etat(connecteur.definition(), connecteur.parametres(), true);
        return Stream.of(
                () -> new ConnecteurId(null),
                () -> new MessageId(null),
                () -> new DefinitionConnecteur(null, connecteur.definition().nom()),
                () -> new DefinitionConnecteur(connecteur.definition().code(), null),
                () -> new ParametresConnecteur("CLINIBASE", null, "DOSSIER", Optional.empty()),
                () -> new Connecteur.Etat(null, connecteur.parametres(), true),
                () -> new Connecteur.Etat(connecteur.definition(), null, true),
                () -> new Connecteur(null, connecteur.locataire(), etat),
                () -> new Connecteur(connecteur.id(), null, etat),
                () -> new MessageEntrant.Reception(null, "A01", StatutMessage.TRAITE, Optional.empty(), Instant.EPOCH),
                () -> new MessageEntrant.Reception("M1", null, StatutMessage.TRAITE, Optional.empty(), Instant.EPOCH),
                () -> new MessageEntrant.Reception("M1", "A01", null, Optional.empty(), Instant.EPOCH),
                () -> new MessageEntrant.Reception("M1", "A01", StatutMessage.TRAITE, null, Instant.EPOCH),
                () -> new MessageEntrant.Reception("M1", "A01", StatutMessage.TRAITE, Optional.empty(), null),
                () -> new MessageEntrant(null, connecteur.locataire(), connecteur.id(), reception),
                () -> new MessageEntrant(message, null, connecteur.id(), reception),
                () -> new MessageEntrant(message, connecteur.locataire(), null, reception),
                () -> new MessageEntrant(message, connecteur.locataire(), connecteur.id(), null));
    }

    @ParameterizedTest
    @MethodSource("refus")
    void doitPorterUnCodeStable(ExceptionMetier refus, String code) {
        // Act
        String porte = refus.code();

        // Assert
        assertThat(porte).isEqualTo(code);
    }

    static Stream<Arguments> refus() {
        return Stream.of(
                Arguments.of(new CodeConnecteurDejaUtilise(), "integration.connecteur.code-deja-utilise"),
                Arguments.of(new ConnecteurDejaActif(), "integration.connecteur.deja-actif"),
                Arguments.of(new ConnecteurDesactive(), "integration.connecteur.desactive"),
                Arguments.of(new ConnecteurIntrouvable(), "integration.connecteur.introuvable"),
                Arguments.of(new EvenementNonPrisEnCharge(), "integration.evenement-non-pris-en-charge"),
                Arguments.of(new FusionAValider(), "integration.fusion-a-valider"),
                Arguments.of(new IdentifiantAbsent(), "integration.identifiant-absent"),
                Arguments.of(new IdentiteAmbigue(), "patient.identite.ambigue"),
                Arguments.of(new UniteInconnue(), "integration.unite-inconnue"));
    }
}
