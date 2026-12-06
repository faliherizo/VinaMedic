package ca.vinaitsolution.vinamedic.integration.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.DoseNonPriseEnCharge;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.MessageIntrouvable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.MessageNonRejouable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.PatientNonRapproche;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ContenuIndechiffrable;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.IdentifiantSourceInvalide;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.ReceptionOccupee;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.RejeuNonJournalise;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.SegmentObligatoireAbsent;
import ca.vinaitsolution.vinamedic.integration.domaine.service.AnalyseurHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdministration;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageOrdonnance;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessagePharmacieIncomplet;
import ca.vinaitsolution.vinamedic.integration.doublure.RasFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Analyse des messages de pharmacie HL7 v2.5.1 (VM-04, docs/stories/VM-04.md §4.2) : champs lus, bornes, illisibles. */
class AnalyseurPharmacieTest {

    private static final String MSH = "MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||RAS^O17|GX-1|P|2.5.1";
    private static final String PID = "PID|1||TREJ85041299^^^RAMQ^JHN||Tremblay^Jeanne||19850412";
    private static final String RXA = "RXA|0|1|202611270800||GX-PIPTAZ45^Pip-tazo|4.5|g";

    private static String message(String... segments) {
        return String.join("\r", Stream.concat(Stream.of(MSH, PID), Stream.of(segments)).toList());
    }

    @Test
    void doitLireLaDoseEtSonOrdreDuMessageDeReference() {
        // Act
        MessageHl7 message = AnalyseurHl7.analyser(RasFabrique.ras("GX-1").visite("V-1001").texte());

        // Assert
        assertThat(message).isInstanceOf(MessageAdministration.class);
        MessageAdministration ras = (MessageAdministration) message;
        assertThat(ras.evenement()).isEqualTo("O17");
        assertThat(ras.controle()).isEqualTo("GX-1");
        assertThat(ras.numeroVisite()).contains("V-1001");
        assertThat(ras.patient().identifiants()).hasSize(1);
        assertThat(ras.doses()).containsExactly(new MessageAdministration.Dose("EXE-77-1", Optional.of("ORD-77"),
                Optional.of("Q8H"), LocalDateTime.parse("2026-11-27T08:00"), new MessageAdministration.Produit("GX-PIPTAZ45",
                new BigDecimal("4.5"), "g", "IV"), "CP", "A", Optional.empty()));
    }

    @Test
    void doitLireUneDoseParRxaEtUnContexteParOrdre() {
        // Arrange
        String brut = message("PV1|1|I", "NTE|1||ignoré", "ORC|RE||EXE-1", RXA, "RXA|0|2|202611271600||GX-VANCO1G|1|g", "RXR|IV",
                "ORC|RE|ORD-2|EXE-2", "RXE|^Q12H&0800^^20261127|GX-MERO1G|1||g", "RXA|0|1|202611270900||GX-MERO1G|1|g", "RXR|PO");

        // Act
        MessageAdministration ras = (MessageAdministration) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(ras.numeroVisite()).isEmpty();
        assertThat(ras.doses()).extracting(MessageAdministration.Dose::identifiant, MessageAdministration.Dose::ordonnance,
                MessageAdministration.Dose::frequence, dose -> dose.produit().codeVoie()).containsExactly(
                org.assertj.core.groups.Tuple.tuple("EXE-1-1", Optional.empty(), Optional.empty(), "IV"),
                org.assertj.core.groups.Tuple.tuple("EXE-1-2", Optional.empty(), Optional.empty(), "IV"),
                org.assertj.core.groups.Tuple.tuple("EXE-2-1", Optional.of("ORD-2"), Optional.of("Q12H"), "PO"));
    }

    /** ORC-12 (XCN) : identifiant, puis nom « famille, prénom » ; un nom partiel garde ce qui est transmis (VM-18). */
    static Stream<Arguments> prescripteurs() {
        return Stream.of(
                Arguments.of("ORC|RE||EXE-1|||||||||1234567^Tremblay^Anne", Optional.of(new MessageAdministration.Prescripteur("1234567",
                        Optional.of("Tremblay, Anne")))),
                Arguments.of("ORC|RE||EXE-1|||||||||1234567^Tremblay", Optional.of(new MessageAdministration.Prescripteur("1234567",
                        Optional.of("Tremblay")))),
                Arguments.of("ORC|RE||EXE-1|||||||||1234567", Optional.of(new MessageAdministration.Prescripteur("1234567",
                        Optional.empty()))),
                Arguments.of("ORC|RE||EXE-1|||||||||1234567^^Anne", Optional.of(new MessageAdministration.Prescripteur("1234567",
                        Optional.of("Anne")))),
                Arguments.of("ORC|RE||EXE-1|||||||||^Tremblay^Anne", Optional.empty()),
                Arguments.of("ORC|RE||EXE-1", Optional.empty()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("prescripteurs")
    void doitLireLeMedecinPrescripteurDeLOrdre(String orc, Optional<MessageAdministration.Prescripteur> attendu) {
        // Arrange
        String brut = message(orc, RXA, "RXR|IV");

        // Act
        MessageAdministration ras = (MessageAdministration) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(ras.doses().getFirst().prescripteur()).isEqualTo(attendu);
    }

    @Test
    void doitPrefererLaFrequenceDeTq1ACelleDeRxe() {
        // Arrange
        String brut = message("ORC|RE||EXE-1", "TQ1|1||Q6H", "RXE|^Q12H|GX|1||g", RXA, "RXR|IV");

        // Act
        MessageAdministration ras = (MessageAdministration) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(ras.doses().getFirst().frequence()).contains("Q6H");
    }

    @ParameterizedTest(name = "« {0} », « {1} » : aucune fréquence")
    @CsvSource(delimiter = '#', value = {"TQ1|1||#RXE|^|GX|1||g", "TQ1|1#RXE|20261127|GX|1||g", "NTE|1#NTE|2"})
    void doitIgnorerUneFrequenceVide(String tq1, String rxe) {
        // Arrange
        String brut = message("ORC|RE||EXE-1", tq1, rxe, RXA, "RXR|IV");

        // Act
        MessageAdministration ras = (MessageAdministration) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(ras.doses().getFirst().frequence()).isEmpty();
    }

    @ParameterizedTest(name = "{0} : RDE/RDS sans effet")
    @CsvSource({"RDE^O11,RDE", "RDS^O13,RDS"})
    void doitLireLEnteteDUneOrdonnanceOuDUneDistribution(String type, String famille) {
        // Arrange
        String brut = "MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||" + type + "|GX-2|P|2.5.1";

        // Act
        MessageHl7 message = AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message).isEqualTo(new MessageOrdonnance(famille, type.substring(4), "GX-2"));
    }

    static Stream<Arguments> incomplets() {
        String orc = "ORC|RE||EXE-1";
        return Stream.of(Arguments.of("sans ordre", message(RXA, "RXR|IV")),
                Arguments.of("ordre sans RXA", message(orc, "RXR|IV")),
                Arguments.of("ordre sans RXR", message(orc, RXA)),
                Arguments.of("RXR sans voie", message(orc, RXA, "RXR|")),
                Arguments.of("ordre sans identifiant", message("ORC|RE", RXA, "RXR|IV")),
                Arguments.of("ordonnance sans ordre exécuté (ORC-2 jamais pris pour ORC-3)", message("ORC|RE|ORD-1", RXA, "RXR|IV")),
                Arguments.of("RXA sans rang", message(orc, "RXA|0||202611270800||GX|1|g", "RXR|IV")),
                Arguments.of("RXA sans instant", message(orc, "RXA|0|1|||GX|1|g", "RXR|IV")),
                Arguments.of("RXA sans médicament", message(orc, "RXA|0|1|202611270800|||1|g", "RXR|IV")),
                Arguments.of("RXA sans quantité", message(orc, "RXA|0|1|202611270800||GX||g", "RXR|IV")),
                Arguments.of("quantité non numérique", message(orc, "RXA|0|1|202611270800||GX|4,5|g", "RXR|IV")),
                Arguments.of("quantité trop longue", message(orc, "RXA|0|1|202611270800||GX|" + "1".repeat(21) + "|g", "RXR|IV")),
                Arguments.of("RXA sans unité", message(orc, "RXA|0|1|202611270800||GX|1|", "RXR|IV")),
                Arguments.of("statut trop long", message(orc, RXA + "|||||||||||||COMPLETE-XYZ", "RXR|IV")),
                Arguments.of("ordonnance trop longue", message("ORC|RE|" + "O".repeat(61) + "|EXE-1", RXA, "RXR|IV")),
                Arguments.of("prescripteur trop long", message("ORC|RE||EXE-1|||||||||" + "1".repeat(61), RXA, "RXR|IV")),
                Arguments.of("fréquence trop longue", message(orc, "TQ1|1||" + "Q".repeat(21), RXA, "RXR|IV")),
                Arguments.of("trop d'ordres", message(Stream.generate(() -> String.join("\r", orc, RXA, "RXR|IV")).limit(21)
                        .toArray(String[]::new))),
                Arguments.of("trop de doses", message(Stream.concat(Stream.of(orc), Stream.concat(Stream.generate(() -> RXA)
                        .limit(51), Stream.of("RXR|IV"))).toArray(String[]::new))),
                Arguments.of("sans PID", MSH + "\r" + orc + "\r" + RXA + "\rRXR|IV"));
    }

    @ParameterizedTest(name = "{0} : incomplet, mis en quarantaine")
    @MethodSource("incomplets")
    void doitTenirPourIncompletUnRasAuSegmentOuChampObligatoireAbsent(String cas, String brut) {
        // Act
        MessageHl7 message = AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message).isEqualTo(new MessagePharmacieIncomplet("O17", "GX-1",
                MessagePharmacieIncomplet.Defaut.SEGMENT_OBLIGATOIRE_ABSENT));
    }

    static Stream<Arguments> identifiantsInvalides() {
        String orc = "ORC|RE||EXE-1";
        return Stream.of(Arguments.of("RXA-2 non numérique (HL7 NM)", message(orc, "RXA|0|A1|202611270800||GX|1|g", "RXR|IV")),
                Arguments.of("RXA-2 décimal", message(orc, "RXA|0|1.5|202611270800||GX|1|g", "RXR|IV")),
                Arguments.of("clé plus longue que la colonne (60)", message("ORC|RE||" + "E".repeat(59), RXA, "RXR|IV")),
                Arguments.of("ORC-3 plus long que la colonne", message("ORC|RE||" + "E".repeat(61), RXA, "RXR|IV")));
    }

    @ParameterizedTest(name = "{0} : identifiant source invalide")
    @MethodSource("identifiantsInvalides")
    void doitSignalerUnIdentifiantSourceInvalide(String cas, String brut) {
        // Act
        MessageHl7 message = AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(message).isEqualTo(new MessagePharmacieIncomplet("O17", "GX-1",
                MessagePharmacieIncomplet.Defaut.IDENTIFIANT_SOURCE_INVALIDE));
    }

    @Test
    void doitAdmettreUneCleQuiTientExactementDansLaColonne() {
        // Arrange
        String brut = message("ORC|RE||" + "E".repeat(58), RXA, "RXR|IV");

        // Act
        MessageAdministration ras = (MessageAdministration) AnalyseurHl7.analyser(brut);

        // Assert
        assertThat(ras.doses().getFirst().identifiant()).hasSize(60);
    }

    @Test
    void doitTenirPourIllisibleUnRasSansIdentifiantDeControle() {
        // Arrange
        String brut = "MSH|^~\\&|GESPHARX|PHARM|VinaMedic|SQO|20261127101500||RAS^O17||P|2.5.1\r" + PID;

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> AnalyseurHl7.analyser(brut))
                .satisfies(refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(AnalyseurHl7.ILLISIBLE));
    }

    static Stream<Arguments> refus() {
        return Stream.of(Arguments.of((Supplier<RuntimeException>) DoseNonPriseEnCharge::statut,
                        "integration.pharmacie.statut-non-pris-en-charge"),
                Arguments.of((Supplier<RuntimeException>) DoseNonPriseEnCharge::action,
                        "integration.pharmacie.action-non-prise-en-charge"),
                Arguments.of((Supplier<RuntimeException>) MessageNonRejouable::dejaTraite, "integration.message.non-rejouable"),
                Arguments.of((Supplier<RuntimeException>) MessageNonRejouable::contenuAbsent,
                        "integration.message.contenu-non-conserve"),
                Arguments.of((Supplier<RuntimeException>) MessageIntrouvable::new, "integration.message.introuvable"),
                Arguments.of((Supplier<RuntimeException>) PatientNonRapproche::new, "integration.patient.non-rapproche"),
                Arguments.of((Supplier<RuntimeException>) SegmentObligatoireAbsent::new,
                        "integration.message.segment-obligatoire-absent"),
                Arguments.of((Supplier<RuntimeException>) ContenuIndechiffrable::new, "integration.message.contenu-indechiffrable"),
                Arguments.of((Supplier<RuntimeException>) IdentifiantSourceInvalide::new,
                        "integration.pharmacie.identifiant-source-invalide"),
                Arguments.of((Supplier<RuntimeException>) () -> new RejeuNonJournalise(new IllegalArgumentException("refus")),
                        "integration.message.rejeu-non-journalise"),
                Arguments.of((Supplier<RuntimeException>) () -> new ReceptionOccupee(java.time.Duration.ofSeconds(2)),
                        "integration.message.reception-occupee"));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("refus")
    void doitPorterUnCodeStable(Supplier<RuntimeException> refus, String code) {
        // Act
        RuntimeException exception = refus.get();

        // Assert
        assertThat(exception).hasMessage(code);
    }
}
