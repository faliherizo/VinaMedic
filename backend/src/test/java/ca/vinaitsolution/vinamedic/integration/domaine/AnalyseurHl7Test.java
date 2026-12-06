package ca.vinaitsolution.vinamedic.integration.domaine;

import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ContexteCliniqueTransmis;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AnalyseurHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdt;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.PatientTransmis;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Analyse du sous-ensemble ADT de HL7 v2 (ST-01, règle 2 et CA-6) : en-tête, patient, visite, moment de l'événement. */
class AnalyseurHl7Test {

    private static final LocalDateTime MOMENT = LocalDateTime.parse("2026-11-02T08:30");

    @Test
    void doitLireUneAdmissionComplete() {
        // Arrange
        String brut = Hl7Fabrique.adt("A01", "MSG-0001").texte();

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.evenement()).isEqualTo("A01");
        assertThat(message.controle()).isEqualTo("MSG-0001");
        assertThat(message.patient().nom()).isEqualTo("Tremblay");
        assertThat(message.patient().prenom()).isEqualTo("Jeanne");
        assertThat(message.patient().naissance()).contains(LocalDate.parse("1985-04-12"));
        assertThat(message.patient().identifiants()).containsExactly(new PatientTransmis.Identifiant("H-123", "MR"),
                new PatientTransmis.Identifiant("TREJ85041299", "JHN"));
        assertThat(message.visite()).isEqualTo(new MessageAdt.Visite("V-1001", Optional.of("URG"), MOMENT));
    }

    /** ST-13 bis : PID-8 lu dans sa première composante ; absent ou vide, le sexe est absent. */
    @ParameterizedTest
    @CsvSource({"|F, F", "|M^Masculin^HL70001, M", "|, ", "'', "})
    void doitLireLeSexeTransmis(String suitePid, String attendu) {
        // Arrange
        String brut = String.join("\r", Hl7Fabrique.adt("A01", "MSG-0002").entete(), "EVN|A01|202611020830",
                "PID|1||H-123^^^HULL^MR||Tremblay^Jeanne||19850412" + suitePid, Hl7Fabrique.adt("A01", "MSG-0002").pv1("202611020830", ""));

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.patient().sexe()).isEqualTo(Optional.ofNullable(attendu));
    }

    /** ST-16 a, H-1 à H-4 : médecin PV1-7, spécialité PV1-10, raison PV2-3, DG1 de type A de préférence. */
    @Test
    void doitLireLeContexteClinique() {
        // Arrange
        String brut = String.join("\r", Hl7Fabrique.adt("A01", "MSG-0003").entete(), "EVN|A01|202611020830",
                "PID|1||H-123^^^HULL^MR||Tremblay^Jeanne||19850412|F", pv1Clinique("M123^Tremblay^Marie", "MED"),
                "PV2|||ORTHO^Orthopedie", "DG1|1||Z00^Examen^I10C|||W", "DG1|2||A41.9^Sepsis^I10C|||A");

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.visite().contexte()).isEqualTo(new ContexteCliniqueTransmis(
                Optional.of(new ContexteCliniqueTransmis.Medecin("M123", "Marie Tremblay")), Optional.of("MED"), Optional.of("ORTHO"),
                Optional.of(new ContexteCliniqueTransmis.Diagnostic("A41.9", "Sepsis", "I10C"))));
    }

    @Test
    void doitRetenirLePremierDiagnosticSansTypeAdmissionEtBornerLesLongueurs() {
        // Arrange
        String brut = String.join("\r", Hl7Fabrique.adt("A01", "MSG-0004").entete(), "EVN|A01|202611020830",
                "PID|1||H-123^^^HULL^MR||Tremblay^Jeanne||19850412|F", pv1Clinique("M9^^", ""), "DG1|1||" + "C".repeat(30) + "|||W");

        // Act
        ContexteCliniqueTransmis contexte = ((MessageAdt) AnalyseurHl7.analyser(brut)).visite().contexte();

        // Assert
        assertThat(contexte.medecinTraitant()).contains(new ContexteCliniqueTransmis.Medecin("M9", ""));
        assertThat(contexte.specialite()).isEmpty();
        assertThat(contexte.raisonAdmission()).isEmpty();
        assertThat(contexte.diagnostic()).contains(new ContexteCliniqueTransmis.Diagnostic("C".repeat(20), "", ""));
        assertThat(contexte.toString()).doesNotContain("CCCC");
    }

    @Test
    void doitLaisserLeContexteVideSansChampsCliniques() {
        // Act
        ContexteCliniqueTransmis contexte = ((MessageAdt) AnalyseurHl7.analyser(Hl7Fabrique.adt("A01", "MSG-0005").texte())).visite().contexte();

        // Assert
        assertThat(contexte.estVide()).isTrue();
        assertThat(contexte).isEqualTo(ContexteCliniqueTransmis.VIDE);
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"A01", "A04"})
    void doitPrendreLeMomentDAdmissionDuPv1PourUneAdmissionOuUneInscription(String evenement) {
        // Arrange
        Hl7Fabrique fabrique = Hl7Fabrique.adt(evenement, "M1");
        String brut = String.join("\n", fabrique.entete(), "EVN|" + evenement + "|202611020900", "PID|1||H-1^^^HULL^MR",
                fabrique.pv1("202611020815", ""));

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.visite().moment()).isEqualTo(LocalDateTime.parse("2026-11-02T08:15"));
    }

    @Test
    void doitPrendreLeMomentDeSortieDuPv1PourUnA03() {
        // Arrange
        Hl7Fabrique fabrique = Hl7Fabrique.adt("A03", "M1");
        String brut = String.join("\r", fabrique.entete(), "EVN|A03|202611051200", "PID|1||H-1^^^HULL^MR",
                fabrique.pv1("202611020815", "202611051130"));

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.visite().moment()).isEqualTo(LocalDateTime.parse("2026-11-05T11:30"));
    }

    @Test
    void doitPrendreLeMomentDeLEvenementPourUnTransfert() {
        // Arrange
        Hl7Fabrique fabrique = Hl7Fabrique.adt("A02", "M1");
        String brut = String.join("\r", fabrique.entete(), "EVN|A02|202611031015", "PID|1||H-1^^^HULL^MR",
                fabrique.pv1("202611020815", ""));

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.visite().moment()).isEqualTo(LocalDateTime.parse("2026-11-03T10:15"));
    }

    @Test
    void doitSeRabattreSurLEvenementQuandLeMomentPropreManque() {
        // Arrange
        Hl7Fabrique fabrique = Hl7Fabrique.adt("A01", "M1");
        String brut = String.join("\r", fabrique.entete(), "EVN|A01|202611020845", "PID|1||H-1^^^HULL^MR",
                fabrique.pv1("", ""));

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.visite().moment()).isEqualTo(LocalDateTime.parse("2026-11-02T08:45"));
    }

    @Test
    void doitAdmettreUneVisiteSansUnite() {
        // Arrange
        String brut = Hl7Fabrique.adt("A03", "M1").unite("").texte();

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.visite().unite()).isEmpty();
    }

    @Test
    void doitTolererUnPatientSansPrenomNiNaissance() {
        // Arrange
        Hl7Fabrique fabrique = Hl7Fabrique.adt("A01", "M1");
        String brut = String.join("\r", fabrique.entete(), "PID|1||H-1^^^HULL^MR||Tremblay", fabrique.pv1(Hl7Fabrique.MOMENT,
                ""));

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.patient().prenom()).isEmpty();
        assertThat(message.patient().naissance()).isEmpty();
    }

    @Test
    void doitIgnorerLesRepetitionsVidesEtGarderLesIdentifiantsSansType() {
        // Arrange
        String brut = Hl7Fabrique.adt("A01", "M1").identifiants("~H-1^^^HULL~^^^X^MR").texte();

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.patient().identifiants()).containsExactly(new PatientTransmis.Identifiant("H-1", ""));
    }

    @Test
    void doitGarderLePremierSegmentRepeteEtIgnorerLesLignesCourtes() {
        // Arrange
        Hl7Fabrique fabrique = Hl7Fabrique.adt("A01", "M1");
        String brut = String.join("\r\n", fabrique.entete(), "ZZ", "PID|1||H-1^^^HULL^MR||Premier",
                "PID|1||H-2^^^HULL^MR||Second", fabrique.pv1(Hl7Fabrique.MOMENT, ""));

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.patient().nom()).isEqualTo("Premier");
    }

    @Test
    void doitTronquerLaNaissanceAuJour() {
        // Arrange
        String brut = Hl7Fabrique.adt("A01", "M1").naissance("198504120000").texte();

        // Act
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message.patient().naissance()).contains(LocalDate.parse("1985-04-12"));
    }

    @Test
    void doitMasquerLesValeursDIdentifiantDansLaTrace() {
        // Arrange
        MessageAdt message = (MessageAdt) AnalyseurHl7.analyser(Hl7Fabrique.adt("A01", "M1").texte());

        // Act
        String trace = message.toString();

        // Assert
        assertThat(trace).doesNotContain("H-123", "TREJ85041299", "Tremblay", "Jeanne").contains("codeHl7=MR", "***");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void doitRefuserUnMessageVide(String brut) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> AnalyseurHl7.analyser(brut))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("message", "integration.message.illisible"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("illisibles")
    void doitRefuserUnMessageIllisible(String cas, String brut) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> AnalyseurHl7.analyser(brut))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("message", "integration.message.illisible"));
    }

    static Stream<Arguments> illisibles() {
        Hl7Fabrique a01 = Hl7Fabrique.adt("A01", "M1");
        String pid = "PID|1||H-1^^^HULL^MR||Tremblay^Jeanne||19850412";
        String pv1 = a01.pv1(Hl7Fabrique.MOMENT, "");
        return Stream.of(
                Arguments.of("sans MSH", String.join("\r", pid, pv1)),
                Arguments.of("MSH tronqué", String.join("\r", "MSH|^~\\&", pid, pv1)),
                Arguments.of("ORU sans OBR", String.join("\r", a01.entete().replace("ADT^A01", "ORU^R01"), pid, pv1)),
                Arguments.of("ni ADT ni ORU", String.join("\r", a01.entete().replace("ADT^A01", "SIU^S12"), pid, pv1)),
                Arguments.of("sans événement", String.join("\r", a01.entete().replace("ADT^A01", "ADT"), pid, pv1)),
                Arguments.of("événement vide", String.join("\r", a01.entete().replace("ADT^A01", "ADT^"), pid, pv1)),
                Arguments.of("événement trop long", String.join("\r",
                        a01.entete().replace("ADT^A01", "ADT^A0123456789"), pid, pv1)),
                Arguments.of("sans contrôle", String.join("\r", Hl7Fabrique.adt("A01", "").entete(), pid, pv1)),
                Arguments.of("contrôle trop long", String.join("\r", Hl7Fabrique.adt("A01", "M".repeat(51)).entete(), pid,
                        pv1)),
                Arguments.of("sans PID", String.join("\r", a01.entete(), pv1)),
                Arguments.of("sans PV1", String.join("\r", a01.entete(), pid)),
                Arguments.of("sans numéro de visite", a01.visite("").texte()),
                Arguments.of("sans moment", String.join("\r", Hl7Fabrique.adt("A02", "M1").entete(), pid,
                        a01.pv1("", ""))),
                Arguments.of("moment trop court", a01.texte("2026110208")),
                Arguments.of("moment impossible", String.join("\r", a01.entete(), pid, a01.pv1("202613020830", ""))),
                Arguments.of("naissance impossible", a01.naissance("19851340").texte()),
                Arguments.of("naissance tronquée", a01.naissance("1985").texte()));
    }

    @Test
    void doitConserverLesIdentifiantsDansLOrdreRecu() {
        // Arrange
        String brut = Hl7Fabrique.adt("A01", "M1").identifiants("B^^^X^JHN~A^^^X^MR").texte();

        // Act
        List<PatientTransmis.Identifiant> identifiants = ((MessageAdt) AnalyseurHl7.analyser(brut)).patient().identifiants();

        // Assert
        assertThat(identifiants).extracting(PatientTransmis.Identifiant::codeHl7).containsExactly("JHN", "MR");
    }

    private static String pv1Clinique(String medecin, String specialite) {
        String[] champs = Hl7Fabrique.adt("A01", "X").pv1("202611020830", "").split("\\|", -1);
        champs[7] = medecin;
        champs[10] = specialite;
        return String.join("|", champs);
    }
}
