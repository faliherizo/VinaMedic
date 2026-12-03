package ca.vinaitsolution.vinamedic.intervention.infrastructure.dossier;

import ca.vinaitsolution.vinamedic.intervention.application.port.EnvoiDossierUsager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Message HL7 d'un dépôt (VM-13c, ADR 0060) : MDM^T02 puis T10, champs par position, échappement, lecture de l'accusé. */
class MessageMdmTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-02T15:10:00Z");
    private static final ZoneId FUSEAU = ZoneId.of("America/Toronto");

    private static List<String> segments(String message) {
        return Arrays.asList(message.split("\r"));
    }

    private static String champ(String segment, int rang) {
        return segment.split("\\|", -1)[rang];
    }

    @Test
    void doitComposerUnOriginalAvecLeContenuMinimalEtLePdfEnBase64() {
        // Act
        List<String> message = segments(MessageMdm.composer(DocumentsDeposes.original(), MAINTENANT, FUSEAU));

        // Assert
        assertThat(message).extracting(segment -> segment.substring(0, 3)).containsExactly("MSH", "EVN", "PID", "PV1", "TXA", "OBX");
        assertThat(champ(message.get(0), 8)).isEqualTo("MDM^T02^MDM_T02");
        assertThat(champ(message.get(0), 9)).isEqualTo("0A1B2C3D4E5F4A6B8C7D");
        assertThat(champ(message.get(0), 6)).isEqualTo("20261202101000");
        assertThat(champ(message.get(2), 3)).isEqualTo("D-0042^^^^MR");
        assertThat(champ(message.get(2), 5)).isEqualTo("Tremblay\\F\\Côté^Gisèle\\S\\Anne");
        assertThat(champ(message.get(2), 7)).isEqualTo("19480302");
        assertThat(champ(message.get(3), 19)).isEqualTo("V-123");
        assertThat(champ(message.get(4), 2)).isEqualTo("NOTE-ATB");
        assertThat(champ(message.get(4), 12)).isEqualTo(DocumentsDeposes.NOTE + "-v1");
        assertThat(champ(message.get(4), 13)).isEmpty();
        assertThat(champ(message.get(4), 17)).isEqualTo("AU");
        assertThat(champ(message.get(4), 22)).isEqualTo("^Léa Roy^^^^^^^^^^^^^20261202100405");
        assertThat(champ(message.get(5), 5)).isEqualTo("VINAMEDIC^AP^PDF^Base64^JVBERg==");
    }

    @Test
    void doitComposerUnRemplacementQuiCiteLaVersionRemplacee() {
        // Act
        List<String> message = segments(MessageMdm.composer(DocumentsDeposes.remplacement(), MAINTENANT, FUSEAU));

        // Assert
        assertThat(champ(message.get(0), 8)).isEqualTo("MDM^T10^MDM_T02");
        assertThat(champ(message.get(1), 1)).isEqualTo("T10");
        assertThat(champ(message.get(4), 12)).isEqualTo(DocumentsDeposes.NOTE + "-v2");
        assertThat(champ(message.get(4), 13)).isEqualTo(DocumentsDeposes.NOTE + "-v1");
    }

    @Test
    void doitLaisserVidesLesChampsSansValeur() {
        // Act
        List<String> message = segments(MessageMdm.composer(DocumentsDeposes.sansSignatureNiDossier(), MAINTENANT, FUSEAU));

        // Assert
        assertThat(champ(message.get(2), 3)).isEqualTo("^^^^MR");
        assertThat(champ(message.get(3), 19)).isEmpty();
        assertThat(champ(message.get(4), 4)).isEmpty();
        assertThat(champ(message.get(4), 22)).isEmpty();
    }

    @Test
    void doitEchapperChaqueSeparateurEtRemplacerLesFinsDeLigne() {
        // Act
        String echappe = MessageMdm.echapper("a\\b|c^d~e&f\r\ng");

        // Assert
        assertThat(echappe).isEqualTo("a\\E\\b\\F\\c\\S\\d\\R\\e\\T\\f  g");
    }

    @ParameterizedTest(name = "« {0} » (¶ : fin de segment) → accepté {1}, motif {2}")
    @CsvSource(delimiter = ';', value = {
            "MSH|^~\\&|DCI¶MSA|AA|CTRL;true;",
            "MSH|^~\\&|DCI¶MSA|CA|CTRL;true;",
            "MSH|^~\\&|DCI¶MSA|AE|CTRL|Dossier inconnu;false;accuse-AE",
            "MSA|AR|CTRL;false;accuse-AR",
            "MSA|CR|CTRL;false;accuse-CR",
            "MSA|ZZ|CTRL;false;accuse-illisible",
            "MSA|AA|AUTRE;false;accuse-illisible",
            "MSA|AA;false;accuse-illisible",
            "MSH|^~\\&|DCI;false;accuse-illisible"})
    void doitLireLAccuseDuMoteurPourCeMessageSeulement(String reponse, boolean estAccepte, String motif) {
        // Arrange
        String trame = reponse.replace('¶', '\r');

        // Act
        EnvoiDossierUsager.Accuse accuse = MessageMdm.lireAccuse(trame, "CTRL");

        // Assert
        assertThat(accuse.estAccepte()).isEqualTo(estAccepte);
        assertThat(accuse.motif().orElse(null)).isEqualTo(motif);
    }
}
