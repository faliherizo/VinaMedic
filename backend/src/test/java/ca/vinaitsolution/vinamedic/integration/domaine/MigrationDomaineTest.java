package ca.vinaitsolution.vinamedic.integration.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.integration.domaine.service.DecoupageLotHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.BilanLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.IssueMessageLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageLot;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.RejetsCause;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Lots de migration (ST-10, ADR 0023) : découpage au segment MSH, enveloppes ignorées, bilan et taux de rejet. */
class MigrationDomaineTest {

    private static final String MSH_1 = "MSH|^~\\&|CLINIBASE|HULL|VinaMedic|SQO|20201102083000||ADT^A01|HIST-1|P|2.5";
    private static final String MSH_2 = "MSH|^~\\&|CLINIBASE|HULL|VinaMedic|SQO|20201102083000||ADT^A03|HIST-2|P|2.5";

    @Test
    void doitDecouperAuSegmentMshEnIgnorantLesEnveloppes() {
        // Arrange
        String lot = String.join("\n", "FHS|^~\\&|CLINIBASE", "BHS|^~\\&|CLINIBASE", MSH_1, "PID|1||H-1", "", MSH_2, "PID|1||H-2", "BTS|2",
                "FTS|1");

        // Act
        List<MessageLot> messages = DecoupageLotHl7.decouper(lot);

        // Assert
        assertThat(messages).containsExactly(new MessageLot(MSH_1 + "\rPID|1||H-1", "HIST-1"), new MessageLot(MSH_2 + "\rPID|1||H-2", "HIST-2"));
    }

    @Test
    void doitFaireDesLignesOrphelinesUnMessageSansControle() {
        // Act
        List<MessageLot> messages = DecoupageLotHl7.decouper("PID|1||H-1\r\nMSH|^~\\&|X|Y|Z|W|1||ADT^A01||P|2.5\r\n" + MSH_1.replace("HIST-1",
                "C".repeat(60)));

        // Assert
        assertThat(messages).extracting(MessageLot::controle).containsExactly("sans-controle", "sans-controle", "C".repeat(50));
    }

    @Test
    void doitGarderUneLigneCourteDansLeMessageEnCours() {
        // Act
        List<MessageLot> messages = DecoupageLotHl7.decouper(MSH_1 + "\nZ1");

        // Assert
        assertThat(messages).containsExactly(new MessageLot(MSH_1 + "\rZ1", "HIST-1"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "\r\n", "FHS|^~\\&|X\nFTS|0"})
    void doitRefuserUnLotVide(String lot) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DecoupageLotHl7.decouper(lot)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("contenu", "integration.lot.vide")));
    }

    @Test
    void doitRefuserUnLotTropVolumineux() {
        // Arrange
        String lot = (MSH_1 + "\n").repeat(DecoupageLotHl7.MAXIMUM + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DecoupageLotHl7.decouper(lot)).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("contenu", "integration.lot.trop-volumineux")));
    }

    @Test
    void doitCompterChaqueIssueEtGrouperLesRejetsParCause() {
        // Arrange
        BilanLot bilan = BilanLot.VIDE.compter(IssueMessageLot.TRAITE, Optional.empty(), "A")
                .compter(IssueMessageLot.SANS_EFFET, Optional.empty(), "B").compter(IssueMessageLot.DOUBLON, Optional.empty(), "C")
                .compter(IssueMessageLot.REJETE, Optional.of("integration.unite-inconnue"), "D")
                .compter(IssueMessageLot.REJETE, Optional.of("integration.unite-inconnue"), "E");

        // Act
        BilanLot apres = bilan.compter(IssueMessageLot.REJETE, Optional.empty(), "F");

        // Assert
        assertThat(apres.lus()).isEqualTo(6);
        assertThat(apres.tauxRejet()).isEqualByComparingTo("50.00");
        assertThat(apres.causes()).containsEntry("integration.unite-inconnue", new RejetsCause(2, List.of("D", "E")))
                .containsEntry("integration.lot.cause-inconnue", new RejetsCause(1, List.of("F")));
    }

    @Test
    void doitBornerLesEchantillonsACinqParCause() {
        // Arrange
        RejetsCause cause = new RejetsCause(5, List.of("1", "2", "3", "4", "5"));

        // Act
        RejetsCause suite = cause.plus("6");

        // Assert
        assertThat(suite).isEqualTo(new RejetsCause(6, List.of("1", "2", "3", "4", "5")));
    }

    @Test
    void doitDonnerUnTauxNulPourUnBilanVideEtTaireLeContenu() {
        // Act
        String trace = new MessageLot(MSH_1, "HIST-1").toString();

        // Assert
        assertThat(BilanLot.VIDE.tauxRejet()).isEqualByComparingTo("0");
        assertThat(trace).doesNotContain("CLINIBASE").contains("HIST-1");
    }
}
