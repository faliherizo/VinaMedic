package ca.vinaitsolution.vinamedic.integration.domaine;

import ca.vinaitsolution.vinamedic.integration.domaine.service.AccuseHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeAccuse;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.IssueReception;
import ca.vinaitsolution.vinamedic.integration.doublure.Hl7Fabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Accusé HL7 en mode original (ST-15 règle 5) : inversion des parties, MSA, ERR selon la version, valeurs reprises neutralisées. */
class AccuseHl7Test {

    private static final AccuseHl7.Emission EMISSION = new AccuseHl7.Emission("ACK-0001", Instant.parse("2026-11-20T15:04:05Z"));

    @Test
    void doitAccepterEnInversantEmetteurEtDestinataire() {
        // Arrange
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete(Hl7Fabrique.adt("A01", "MSG-0001").texte());

        // Act
        String accuse = AccuseHl7.accuse(recu, new IssueReception.Acceptee(), EMISSION);

        // Assert
        assertThat(accuse).isEqualTo("MSH|^~\\&|VinaMedic|SQO|CLINIBASE|HULL|20261120150405||ACK^A01^ACK|ACK-0001|P|2.5\rMSA|AA|MSG-0001|");
    }

    @Test
    void doitPorterLeMotifEnMsaEtEnErrAPartirDeLaVersion25() {
        // Arrange
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete(Hl7Fabrique.adt("A01", "MSG-0002").texte());

        // Act
        String accuse = AccuseHl7.accuse(recu, new IssueReception.EnErreur("integration.unite-inconnue"), EMISSION);

        // Assert
        assertThat(accuse.split("\r")).containsExactly(
                "MSH|^~\\&|VinaMedic|SQO|CLINIBASE|HULL|20261120150405||ACK^A01^ACK|ACK-0001|P|2.5",
                "MSA|AE|MSG-0002|integration.unite-inconnue",
                "ERR|||207^^HL70357^integration.unite-inconnue^^99VMD|E");
    }

    @Test
    void doitNePorterLeMotifQuEnMsaAvantLaVersion25() {
        // Arrange
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete("MSH|^~\\&|LABO|HULL|VinaMedic|SQO|20261102||ORU^R01|R-1|T|2.3.1\rPID|1");

        // Act
        String accuse = AccuseHl7.accuse(recu, new IssueReception.Rejetee("integration.connecteur.desactive"), EMISSION);

        // Assert
        assertThat(accuse.split("\r")).containsExactly(
                "MSH|^~\\&|VinaMedic|SQO|LABO|HULL|20261120150405||ACK^R01^ACK|ACK-0001|T|2.3.1",
                "MSA|AR|R-1|integration.connecteur.desactive");
    }

    @ParameterizedTest(name = "« {0} »")
    @NullAndEmptySource
    @ValueSource(strings = {"Bonjour, ceci n'est pas un message HL7", "MSH#^~\\&#APP#ETAB"})
    void doitAccuserUnTexteSansEnTeteLisibleAvecDesValeursParDefaut(String brut) {
        // Arrange
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete(brut);

        // Act
        String accuse = AccuseHl7.accuse(recu, new IssueReception.Rejetee("integration.message.illisible"), EMISSION);

        // Assert
        assertThat(recu).isEqualTo(AccuseHl7.EnteteRecu.VIDE);
        assertThat(accuse.split("\r")).containsExactly("MSH|^~\\&|||||20261120150405||ACK^^ACK|ACK-0001|P|2.5",
                "MSA|AR||integration.message.illisible", "ERR|||207^^HL70357^integration.message.illisible^^99VMD|E");
    }

    @Test
    void doitTrouverLEnTeteApresDesLignesParasites() {
        // Arrange
        String brut = "\n\nMSH|^~\\&|APP|ETAB|VinaMedic|SQO|20261102||ADT^A03|C-9|P|2.6^CAN";

        // Act
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete(brut);

        // Assert
        assertThat(recu).isEqualTo(new AccuseHl7.EnteteRecu("APP", "ETAB", "VinaMedic", "SQO", "A03", "C-9", "P", "2.6"));
    }

    @Test
    void doitLaisserMsa2VideQuandLeControleDepasseSaLongueur() {
        // Arrange
        String brut = "MSH|^~\\&|APP|ETAB|VinaMedic|SQO|20261102||ADT^A01|" + "C".repeat(51) + "|P|2.5";

        // Act
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete(brut);

        // Assert
        assertThat(recu.controle()).isEmpty();
    }

    @Test
    void doitLireUnEnTeteTronqueSansExiger() {
        // Arrange
        String brut = "MSH|^~\\&|APP|ETAB|VinaMedic|SQO|20261102||ADT";

        // Act
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete(brut);

        // Assert
        assertThat(recu).isEqualTo(new AccuseHl7.EnteteRecu("APP", "ETAB", "VinaMedic", "SQO", "", "", "", ""));
    }

    @Test
    void doitNeutraliserLesSeparateursEtBornerLesValeursReprises() {
        // Arrange
        String brut = "MSH|^~\\&|AP~P\\X&Y|ETAB\u0007|" + "D".repeat(200) + "|SQO|20261102||ADT^A01EVENEMENTLONG|C-1|P|2.5";

        // Act
        AccuseHl7.EnteteRecu recu = AccuseHl7.entete(brut);

        // Assert
        assertThat(recu.application()).isEqualTo("APPXY");
        assertThat(recu.etablissement()).isEqualTo("ETAB");
        assertThat(recu.destinataire()).hasSize(180);
        assertThat(recu.evenement()).isEqualTo("A01EVENEME");
    }

    @Test
    void doitNeutraliserLeMotifEtLIdentifiantDeLAccuse() {
        // Arrange
        AccuseHl7.Emission emission = new AccuseHl7.Emission("A|B", Instant.parse("2026-11-20T15:04:05Z"));

        // Act
        String accuse = AccuseHl7.accuse(AccuseHl7.EnteteRecu.VIDE, new IssueReception.EnErreur("code|\rMSH|faux"), emission);

        // Assert
        assertThat(accuse.split("\r")).hasSize(3);
        assertThat(accuse).contains("|AB|P|2.5").contains("MSA|AE||codeMSHfaux");
    }

    @ParameterizedTest(name = "version {0} : ERR {1}")
    @CsvSource({"2.5, true", "2.5.1, true", "2.6, true", "2.10, true", "2.3, false", "2.4, false", "2.31, true", "3.0, false", "2, false",
        "2.x, false", "2..5, false", "2.99999999999999999999, true"})
    void doitPorterErrSelonLaVersion(String version, boolean attendu) {
        // Arrange
        AccuseHl7.EnteteRecu recu = new AccuseHl7.EnteteRecu("", "", "", "", "A01", "C-1", "P", version);

        // Act
        boolean porteErr = AccuseHl7.accuse(recu, new IssueReception.EnErreur("x"), EMISSION).contains("\rERR|");

        // Assert
        assertThat(porteErr).isEqualTo(attendu);
    }

    @Test
    void doitAssocierChaqueIssueASonCodeEtSonMotif() {
        // Arrange (issues fournies)

        // Act
        Optional<String> motifAcceptee = new IssueReception.Acceptee().motif();

        // Assert
        assertThat(motifAcceptee).isEmpty();
        assertThat(new IssueReception.Acceptee().code()).isEqualTo(CodeAccuse.AA);
        assertThat(new IssueReception.EnErreur("m").code()).isEqualTo(CodeAccuse.AE);
        assertThat(new IssueReception.Rejetee("m").code()).isEqualTo(CodeAccuse.AR);
        assertThat(new IssueReception.Rejetee("m").motif()).contains("m");
    }
}
