package ca.vinaitsolution.vinamedic.integration.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AnalyseurHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOru;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.PatientTransmis;
import ca.vinaitsolution.vinamedic.integration.doublure.OruFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;

/** Analyse des ORU^R01 (ST-01 bis, règle 3) : groupes OBR, spécimen SPM ou OBR-15, observations codées, bornes. */
class AnalyseurOruTest {

    private static final LocalDateTime PRELEVEMENT = LocalDateTime.parse("2026-11-02T07:00");

    @Test
    void doitLireLEnteteLePatientEtLeResultat() {
        // Arrange
        String brut = OruFabrique.oru("ORU-1").texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.evenement()).isEqualTo("R01");
        assertThat(message.controle()).isEqualTo("ORU-1");
        assertThat(message.patient().identifiants()).containsExactly(new PatientTransmis.Identifiant("H-123", "MR"),
                new PatientTransmis.Identifiant("TREJ85041299", "JHN"));
        assertThat(message.numeroVisite()).isEmpty();
        assertThat(message.demandes()).containsExactly(new MessageOru.Demande("L-1", "F", PRELEVEMENT, "BC",
                List.of(new MessageOru.Observation(OruFabrique.OBSERVATION_ORGANISME, "MRSA")), Optional.empty(), "600-7"));
    }

    @Test
    void doitLireLeNumeroDeVisite() {
        // Arrange
        String brut = OruFabrique.oru("ORU-1").visite("V-1001").texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.numeroVisite()).contains("V-1001");
    }

    @Test
    void doitIgnorerUnPv1SansNumeroDeVisite() {
        // Arrange
        String brut = OruFabrique.oru("ORU-1").texte().replace("\rORC|RE", "\rPV1|1|O\rORC|RE");

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.numeroVisite()).isEmpty();
    }

    @Test
    void doitPrendreLeSpecimenDuSegmentSpmEnPriorite() {
        // Arrange
        String brut = OruFabrique.oru("ORU-1").groupes(OruFabrique.groupeSpm("L-2", "UR", "VRE")).texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.demandes()).singleElement().extracting(MessageOru.Demande::codeSpecimen).isEqualTo("UR");
    }

    @Test
    void doitSeRabattreSurObr15QuandSpm4EstVide() {
        // Arrange
        String groupe = String.join("\r", OruFabrique.obr("L-3", "P", "BC", OruFabrique.PRELEVEMENT), "SPM|1|||");
        String brut = OruFabrique.oru("ORU-1").groupes(groupe).texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.demandes()).singleElement().satisfies(demande -> {
            assertThat(demande.codeSpecimen()).isEqualTo("BC");
            assertThat(demande.observations()).isEmpty();
        });
    }

    @Test
    void doitLireChaqueGroupeObrDansLOrdre() {
        // Arrange
        String brut = OruFabrique.oru("ORU-1").groupes(OruFabrique.groupe("L-1", "P", "BC", "MRSA", "VRE"),
                OruFabrique.groupe("L-2", "C", "UR")).texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.demandes()).extracting(MessageOru.Demande::identifiant, MessageOru.Demande::statut)
                .containsExactly(tuple("L-1", "P"), tuple("L-2", "C"));
        assertThat(message.demandes().getFirst().observations()).extracting(MessageOru.Observation::valeur)
                .containsExactly("MRSA", "VRE");
    }

    @Test
    void doitIgnorerLesObservationsSansCodeOuSansValeur() {
        // Arrange
        String groupe = String.join("\r", OruFabrique.obr("L-1", "F", "BC", OruFabrique.PRELEVEMENT),
                "OBX|1|NM|^Sans code||12", "OBX|2|CWE|11475-1^Microorganisme^LN||", "OBX|3|CWE|11475-1||ESCO^E. coli^L");
        String brut = OruFabrique.oru("ORU-1").groupes(groupe).texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.demandes().getFirst().observations())
                .containsExactly(new MessageOru.Observation("11475-1", "ESCO"));
    }

    @Test
    void doitLireLeDetailDUneSensibilite() {
        // Arrange
        String groupe = String.join("\r", OruFabrique.obr("L-1", "F", "BC", OruFabrique.PRELEVEMENT),
                "OBX|1|CWE|11475-1||MRSA^Organisme^L", "OBX|2|SN|PTZ^Pip-tazo^L|1|<=^8|mg/L^mg/L||S~N|||F||||||MIC^CMI",
                "OBX|3|ST|VAN^Vanco^L|1||||R", "OBX|4|NM|MEM|1|16|||");
        String brut = OruFabrique.oru("ORU-1").groupes(groupe).texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.demandes().getFirst().observations()).containsExactly(
                new MessageOru.Observation("11475-1", "MRSA"),
                new MessageOru.Observation("PTZ", "<=8", new MessageOru.Detail("1", "mg/L", "S", "MIC")),
                new MessageOru.Observation("VAN", "", new MessageOru.Detail("1", "", "R", "")),
                new MessageOru.Observation("MEM", "16", new MessageOru.Detail("1", "", "", "")));
    }

    @Test
    void doitGarderLObrEnfantCommeGroupeAvecLaReferenceDeSonParent() {
        // Arrange
        String parent = OruFabrique.groupe("L-1", "F", "BC", "MRSA");
        String enfant = String.join("\r", OruFabrique.obr("L-1-ATB", "P", "BC", OruFabrique.PRELEVEMENT)
                + "|11475-1^2^MRSA&SIL|||^L-1&SIL", "OBX|1|SN|PTZ||<=^8|||S", "OBX|2|SN|MEM");
        String brut = OruFabrique.oru("ORU-1").groupes(parent, enfant).texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.demandes()).extracting(MessageOru.Demande::identifiant, MessageOru.Demande::statut,
                MessageOru.Demande::parent).containsExactly(tuple("L-1", "F", Optional.empty()),
                tuple("L-1-ATB", "P", Optional.of(new MessageOru.Parent("L-1", "2", "MRSA"))));
        assertThat(message.demandes().getLast().observations())
                .containsExactly(new MessageOru.Observation("PTZ", "<=8", new MessageOru.Detail("", "", "S", "")));
    }

    @Test
    void doitAccepterUnObrEnfantDontLeParentEstAbsentDuMessage() {
        // Arrange
        String enfant = OruFabrique.obr("L-9", "F", "BC", OruFabrique.PRELEVEMENT) + "||||L-404";

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(OruFabrique.oru("ORU-1").groupes(enfant).texte());

        // Assert
        assertThat(message.demandes()).singleElement().extracting(MessageOru.Demande::parent)
                .isEqualTo(Optional.of(new MessageOru.Parent("L-404", "", "")));
    }

    @Test
    void doitLireLeParentSansIsolatNiOrganismeQuandOBR26EstPartiel() {
        // Arrange
        String enfant = OruFabrique.obr("L-9", "F", "BC", OruFabrique.PRELEVEMENT) + "|11475-1^3|||L-1^";

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(OruFabrique.oru("ORU-1").groupes(enfant).texte());

        // Assert
        assertThat(message.demandes().getFirst().parent()).contains(new MessageOru.Parent("L-1", "3", ""));
    }

    @Test
    void doitAccepterLesBornesMaximales() {
        // Arrange
        String[] organismes = Stream.iterate(1, rang -> rang + 1).limit(100).map(rang -> "ORG" + rang).toArray(String[]::new);
        String sensibilites = Stream.iterate(1, rang -> rang + 1).limit(100).map(rang -> "OBX|" + rang + "|ST|ATB" + rang
                + "|1||||S").collect(Collectors.joining("\r"));
        String[] groupes = Stream.concat(Stream.of(OruFabrique.groupe("L".repeat(50), "F", "BC", organismes) + "\r" + sensibilites),
                Stream.iterate(2, rang -> rang + 1).limit(19).map(rang -> OruFabrique.groupe("L-" + rang, "F", "BC")))
                .toArray(String[]::new);
        String brut = OruFabrique.oru("ORU-1").groupes(groupes).texte();

        // Act
        MessageOru message = (MessageOru) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.demandes()).hasSize(20);
        assertThat(message.demandes().getFirst().observations()).hasSize(200);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("illisibles")
    void doitRefuserUnOruIllisible(String cas, String brut) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> AnalyseurHl7.analyser(brut))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("message", "integration.message.illisible"));
    }

    static Stream<Arguments> illisibles() {
        OruFabrique oru = OruFabrique.oru("ORU-1");
        String[] vingtEtUn = Stream.iterate(1, rang -> rang + 1).limit(21).map(rang -> OruFabrique.groupe("L-" + rang, "F", "BC"))
                .toArray(String[]::new);
        String[] organismes = Stream.iterate(1, rang -> rang + 1).limit(101).map(rang -> "ORG" + rang).toArray(String[]::new);
        return Stream.of(
                Arguments.of("sans PID", oru.texte().replaceAll("\rPID[^\r]*", "")),
                Arguments.of("sans OBR", oru.groupes("NTE|1||Commentaire").texte()),
                Arguments.of("trop de groupes", oru.groupes(vingtEtUn).texte()),
                Arguments.of("sans identifiant", oru.groupes(OruFabrique.groupe("", "F", "BC")).texte()),
                Arguments.of("identifiant trop long", oru.groupes(OruFabrique.groupe("L".repeat(51), "F", "BC")).texte()),
                Arguments.of("sans statut", oru.groupes(OruFabrique.groupe("L-1", "", "BC")).texte()),
                Arguments.of("sans spécimen", oru.groupes(OruFabrique.groupe("L-1", "F", "")).texte()),
                Arguments.of("sans prélèvement", oru.groupes(OruFabrique.obr("L-1", "F", "BC", "")).texte()),
                Arguments.of("prélèvement impossible", oru.groupes(OruFabrique.obr("L-1", "F", "BC", "202613020700")).texte()),
                Arguments.of("trop d'observations", oru.groupes(OruFabrique.groupe("L-1", "F", "BC", organismes)).texte()),
                Arguments.of("trop d'observations retenues", oru.groupes(OruFabrique.groupe("L-1", "F", "BC") + "\r"
                        + Stream.iterate(1, rang -> rang + 1).limit(201).map(rang -> "OBX|" + rang + "|ST|ATB" + rang + "|1||||S")
                        .collect(Collectors.joining("\r"))).texte()));
    }
}
