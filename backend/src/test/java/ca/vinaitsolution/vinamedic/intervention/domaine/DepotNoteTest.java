package ca.vinaitsolution.vinamedic.intervention.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.DepotNote;
import ca.vinaitsolution.vinamedic.intervention.domaine.evenement.NoteDeposee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotNonRecuperable;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.DepotNonRejouable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DepotId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.DestinationMllp;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StatutDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Dépôt d'une note au dossier de l'usager (VM-13c, ADR 0060, R-1 à R-6) : invariants, envoi, accusé, échec et rejeu. */
class DepotNoteTest {

    private static final Instant SIGNEE = Instant.parse("2026-12-02T15:00:00Z");
    private static final Instant ENVOI = Instant.parse("2026-12-02T15:01:00Z");
    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    private static DepotNote depot(StrategieDepotDossier strategie, Optional<Integer> remplacee) {
        return DepotNote.creer(new DepotNote.Identite(new DepotId(UUID.randomUUID()), LOCATAIRE, new NoteId(UUID.randomUUID()),
                new DepotNote.Versions(3, remplacee), strategie, SIGNEE));
    }

    private static DepotNote echoue() {
        DepotNote depot = depot(StrategieDepotDossier.HL7_MDM, Optional.empty());
        IntStream.range(0, DepotNote.TENTATIVES_MAXIMALES).forEach(essai -> depot.echouer("connexion-impossible", ENVOI));
        return depot;
    }

    @Test
    void doitNaitreEnAttenteSansTentativeNiAccuse() {
        // Act
        DepotNote depot = depot(StrategieDepotDossier.HL7_MDM, Optional.empty());

        // Assert
        assertThat(depot.suivi()).isEqualTo(DepotNote.Suivi.INITIAL);
        assertThat(depot.estRemplacement()).isFalse();
        assertThat(depot.identite().cree()).isEqualTo(SIGNEE);
    }

    @Test
    void doitEtreUnRemplacementQuandUneVersionDeposeeEstRemplacee() {
        // Act
        DepotNote depot = depot(StrategieDepotDossier.RECUPERATION, Optional.of(1));

        // Assert
        assertThat(depot.estRemplacement()).isTrue();
    }

    @Test
    void doitRefuserUnDepotSansStrategieDeDepot() {
        // Arrange
        DepotNote.Versions versions = new DepotNote.Versions(1, Optional.empty());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DepotNote.Identite(new DepotId(UUID.randomUUID()), LOCATAIRE,
                new NoteId(UUID.randomUUID()), versions, StrategieDepotDossier.AUCUN, SIGNEE));
    }

    @Test
    void doitRefuserUnDepotSansStrategie() {
        // Arrange
        DepotNote.Versions versions = new DepotNote.Versions(1, Optional.empty());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DepotNote.Identite(new DepotId(UUID.randomUUID()), LOCATAIRE,
                new NoteId(UUID.randomUUID()), versions, null, SIGNEE));
    }

    @ParameterizedTest(name = "déposée {0}, remplacée {1}")
    @CsvSource({"0,", "2,2", "2,3", "2,0"})
    void doitRefuserDesVersionsIncoherentes(int deposee, Integer remplacee) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DepotNote.Versions(deposee, Optional.ofNullable(remplacee)));
    }

    @Test
    void doitDeposerALAccuseDuMoteurEnGardantSonIdentifiant() {
        // Arrange
        DepotNote depot = depot(StrategieDepotDossier.HL7_MDM, Optional.empty());

        // Act
        depot.deposer("A1B2", ENVOI);

        // Assert
        assertThat(depot.suivi()).isEqualTo(new DepotNote.Suivi(StatutDepotDossier.DEPOSE, 1, Optional.empty(), Optional.of("A1B2"),
                Optional.of(ENVOI)));
    }

    @Test
    void doitResterEnAttenteApresUnEchecPassagerPuisEchouerALaCinquiemeTentative() {
        // Arrange
        DepotNote depot = depot(StrategieDepotDossier.HL7_MDM, Optional.empty());
        depot.echouer("delai-depasse", ENVOI);
        DepotNote.Suivi apresUnEchec = depot.suivi();

        // Act
        DepotNote echoue = echoue();

        // Assert
        assertThat(apresUnEchec).isEqualTo(new DepotNote.Suivi(StatutDepotDossier.EN_ATTENTE, 1, Optional.of("delai-depasse"),
                Optional.empty(), Optional.of(ENVOI)));
        assertThat(echoue.suivi().statut()).isEqualTo(StatutDepotDossier.ECHEC);
        assertThat(echoue.suivi().tentatives()).isEqualTo(DepotNote.TENTATIVES_MAXIMALES);
    }

    @Test
    void doitRefuserDEnvoyerUnDepotARecuperer() {
        // Arrange
        DepotNote recuperation = depot(StrategieDepotDossier.RECUPERATION, Optional.empty());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> recuperation.deposer("A1", ENVOI));
    }

    @Test
    void doitRefuserDEnvoyerUnDepotDejaEnEchec() {
        // Arrange
        DepotNote echoue = echoue();

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> echoue.echouer("delai-depasse", ENVOI));
    }

    @Test
    void doitDeposerALAccuseDeRecuperation() {
        // Arrange
        DepotNote depot = depot(StrategieDepotDossier.RECUPERATION, Optional.empty());

        // Act
        depot.accuser(ENVOI);

        // Assert
        assertThat(depot.suivi().statut()).isEqualTo(StatutDepotDossier.DEPOSE);
        assertThat(depot.suivi().traite()).contains(ENVOI);
    }

    @Test
    void doitRefuserUnSecondAccuseDeRecuperation() {
        // Arrange
        DepotNote depot = depot(StrategieDepotDossier.RECUPERATION, Optional.empty());
        depot.accuser(ENVOI);

        // Act & Assert
        assertThatThrownBy(() -> depot.accuser(ENVOI)).isInstanceOf(DepotNonRecuperable.class);
    }

    @Test
    void doitRefuserLAccuseDUnDepotHl7() {
        // Arrange
        DepotNote depot = depot(StrategieDepotDossier.HL7_MDM, Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> depot.accuser(ENVOI)).isInstanceOf(DepotNonRecuperable.class).hasMessage(DepotNonRecuperable.CODE);
    }

    @Test
    void doitRejouerUnDepotEnEchecDepuisZero() {
        // Arrange
        DepotNote depot = echoue();

        // Act
        depot.rejouer();

        // Assert
        assertThat(depot.suivi()).isEqualTo(DepotNote.Suivi.INITIAL);
    }

    @Test
    void doitRefuserDeRejouerUnDepotQuiNEstPasEnEchec() {
        // Arrange
        DepotNote depot = depot(StrategieDepotDossier.HL7_MDM, Optional.empty());

        // Act & Assert
        assertThatThrownBy(depot::rejouer).isInstanceOf(DepotNonRejouable.class).hasMessage(DepotNonRejouable.CODE);
    }

    static Stream<Arguments> incomplets() {
        DepotNote.Versions versions = new DepotNote.Versions(1, Optional.empty());
        Acteur acteur = new Acteur("vinamedic:depot-dossier");
        return Stream.of(
                Arguments.of("identifiant", (ThrowingCallable) () -> new DepotNote.Identite(null, LOCATAIRE, new NoteId(UUID.randomUUID()),
                        versions, StrategieDepotDossier.HL7_MDM, SIGNEE)),
                Arguments.of("version remplacée", (ThrowingCallable) () -> new DepotNote.Versions(1, null)),
                Arguments.of("accusé", (ThrowingCallable) () -> new DepotNote.Suivi(StatutDepotDossier.DEPOSE, 0, Optional.empty(), null,
                        Optional.empty())),
                Arguments.of("identité", (ThrowingCallable) () -> new DepotNote(null, DepotNote.Suivi.INITIAL)),
                Arguments.of("dépôt", (ThrowingCallable) () -> new DepotId(null)),
                Arguments.of("dépôt des paramètres", (ThrowingCallable) () -> new ParametresNotes(Optional.empty(), null)),
                Arguments.of("stratégie", (ThrowingCallable) () -> new ParametresNotes.Depot(null, Optional.empty())),
                Arguments.of("destination", (ThrowingCallable) () -> new ParametresNotes.Depot(StrategieDepotDossier.AUCUN, null)),
                Arguments.of("usager divulgué", (ThrowingCallable) () -> new NoteDeposee(LOCATAIRE, acteur, UUID.randomUUID(), null)),
                Arguments.of("note divulguée", (ThrowingCallable) () -> new NoteDeposee(LOCATAIRE, acteur, null, UUID.randomUUID())),
                Arguments.of("acteur", (ThrowingCallable) () -> new NoteDeposee(LOCATAIRE, null, UUID.randomUUID(), UUID.randomUUID())),
                Arguments.of("tenant", (ThrowingCallable) () -> new NoteDeposee(null, acteur, UUID.randomUUID(), UUID.randomUUID())));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("incomplets")
    void doitExigerChaqueElement(String element, ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    @ParameterizedTest(name = "hôte « {0} », port {1}")
    @CsvSource({"'',2575", "-moteur,2575", "moteur interne,2575", "moteur.cisss.qc.ca,0", "moteur.cisss.qc.ca,65536"})
    void doitRefuserUneDestinationMalFormeeSurSonChamp(String hote, int port) {
        // Act & Assert
        assertThatThrownBy(() -> new DestinationMllp(hote, port, true)).isInstanceOf(ValidationEchouee.class)
                .satisfies(erreur -> assertThat(((ValidationEchouee) erreur).erreurs()).singleElement()
                        .satisfies(champ -> assertThat(champ.code()).isEqualTo(DestinationMllp.INVALIDE)));
    }

    @Test
    void doitAccepterUnHoteNommeOuUneAdresseEtLesPortsExtremes() {
        // Act
        DestinationMllp destination = new DestinationMllp("10.20.1.5", 65_535, false);

        // Assert
        assertThat(new DestinationMllp("moteur-1.cisss.qc.ca", 1, true).hote()).isEqualTo("moteur-1.cisss.qc.ca");
        assertThat(destination.port()).isEqualTo(65_535);
    }

    @Test
    void doitRefuserUnHoteAbsent() {
        // Act & Assert
        assertThatThrownBy(() -> new DestinationMllp(null, 2575, false)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitExigerLaDestinationPourHl7() {
        // Act & Assert
        assertThatThrownBy(() -> new ParametresNotes.Depot(StrategieDepotDossier.HL7_MDM, Optional.empty())).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneDestinationHorsHl7() {
        // Arrange
        Optional<DestinationMllp> destination = Optional.of(new DestinationMllp("moteur", 2575, false));

        // Act & Assert
        assertThatThrownBy(() -> new ParametresNotes.Depot(StrategieDepotDossier.RECUPERATION, destination))
                .isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitGarderLaDestinationDHl7() {
        // Arrange
        Optional<DestinationMllp> destination = Optional.of(new DestinationMllp("moteur", 2575, false));

        // Act
        ParametresNotes.Depot depot = new ParametresNotes.Depot(StrategieDepotDossier.HL7_MDM, destination);

        // Assert
        assertThat(depot.destination()).isEqualTo(destination);
    }

    @Test
    void doitNeDeposerAucuneNoteParDefaut() {
        // Act
        ParametresNotes.Depot parDefaut = ParametresNotes.AUCUN.depot();

        // Assert
        assertThat(parDefaut).isEqualTo(ParametresNotes.Depot.AUCUN);
    }

    @Test
    void doitNommerLeDepotIntrouvable() {
        // Act
        DepotIntrouvable introuvable = new DepotIntrouvable();

        // Assert
        assertThat(introuvable).hasMessage(DepotIntrouvable.CODE);
    }
}
