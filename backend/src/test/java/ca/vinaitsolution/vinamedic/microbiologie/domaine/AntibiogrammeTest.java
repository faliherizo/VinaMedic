package ca.vinaitsolution.vinamedic.microbiologie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.CorrectionAttendue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.VersionsEpuisees;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique.PRELEVEMENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Versions d'un antibiogramme en ajout seul (VM-05, CA-3, CA-4 ; ADR 0043). */
class AntibiogrammeTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final Antibiogramme antibiogramme = AntibiogrammeFabrique.antibiogramme(locataire, UUID.randomUUID(), PRELEVEMENT);

    @Test
    void doitNaitreEnVersionUn() {
        // Act
        VersionAntibiogramme courante = antibiogramme.courante();

        // Assert
        assertThat(courante.numero()).isEqualTo(1);
        assertThat(courante.statut()).isEqualTo(StatutAntibiogramme.PRELIMINAIRE);
        assertThat(antibiogramme.locataire()).isEqualTo(locataire);
        assertThat(antibiogramme.versions()).containsExactly(courante);
    }

    @Test
    void doitAjouterLaVersionFinaleSansEffacerLaPreliminaire() {
        // Arrange
        VersionAntibiogramme preliminaire = antibiogramme.courante();

        // Act
        boolean ajoutee = antibiogramme.reviser(finale(Interpretation.R));

        // Assert
        assertThat(ajoutee).isTrue();
        assertThat(antibiogramme.versions()).hasSize(2).first().isEqualTo(preliminaire);
        assertThat(antibiogramme.courante().numero()).isEqualTo(2);
        assertThat(antibiogramme.courante().statut()).isEqualTo(StatutAntibiogramme.FINAL);
    }

    @Test
    void doitIgnorerUnRenvoiAuContenuInchange() {
        // Arrange
        VersionAntibiogramme.Reception renvoi = AntibiogrammeFabrique.reception(StatutAntibiogramme.PRELIMINAIRE,
                antibiogramme.courante().constats());

        // Act
        boolean ajoutee = antibiogramme.reviser(renvoi);

        // Assert
        assertThat(ajoutee).isFalse();
        assertThat(antibiogramme.versions()).hasSize(1);
    }

    @Test
    void doitAccepterUnSecondPreliminaire() {
        // Act
        boolean ajoutee = antibiogramme.reviser(AntibiogrammeFabrique.reception(StatutAntibiogramme.PRELIMINAIRE,
                AntibiogrammeFabrique.constats(PRELEVEMENT, AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S))));

        // Assert
        assertThat(ajoutee).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = StatutAntibiogramme.class, names = {"FINAL", "CORRIGE"})
    void doitExigerUneCorrectionApresUnAntibiogrammeDefinitif(StatutAntibiogramme definitif) {
        // Arrange
        antibiogramme.reviser(AntibiogrammeFabrique.reception(definitif, antibiogramme.courante().constats()));
        VersionAntibiogramme.Reception preliminaire = AntibiogrammeFabrique.reception(StatutAntibiogramme.PRELIMINAIRE,
                AntibiogrammeFabrique.constats(PRELEVEMENT, AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S)));

        // Act & Assert
        assertThatExceptionOfType(CorrectionAttendue.class).isThrownBy(() -> antibiogramme.reviser(preliminaire));
    }

    @Test
    void doitAccepterUneCorrectionApresUnFinal() {
        // Arrange
        antibiogramme.reviser(finale(Interpretation.R));

        // Act
        boolean ajoutee = antibiogramme.reviser(AntibiogrammeFabrique.reception(StatutAntibiogramme.CORRIGE,
                antibiogramme.courante().constats()));

        // Assert
        assertThat(ajoutee).isTrue();
        assertThat(antibiogramme.courante().numero()).isEqualTo(3);
    }

    @Test
    void doitBornerLeNombreDeVersions() {
        // Arrange
        IntStream.range(1, Antibiogramme.VERSIONS_MAXIMALES).forEach(rang -> antibiogramme.reviser(
                AntibiogrammeFabrique.reception(StatutAntibiogramme.PRELIMINAIRE, AntibiogrammeFabrique.constats(
                        PRELEVEMENT.plusMinutes(rang), AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S)))));
        VersionAntibiogramme.Reception deTrop = finale(Interpretation.R);

        // Act & Assert
        assertThatExceptionOfType(VersionsEpuisees.class).isThrownBy(() -> antibiogramme.reviser(deTrop));
    }

    @Test
    void doitRefuserUnAntibiogrammeSansVersion() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Antibiogramme(antibiogramme.id(), locataire,
                antibiogramme.rattachement(), List.of()));
    }


    @Test
    void doitRetirerUnIsolatQueLaCultureNeDeclarePlus() {
        // Act
        boolean retire = antibiogramme.retirer(AntibiogrammeFabrique.RECU_LE);

        // Assert
        assertThat(retire).isTrue();
        assertThat(antibiogramme.courante().statut()).isEqualTo(StatutAntibiogramme.RETIRE);
        assertThat(antibiogramme.courante().constats().sensibilites()).isEmpty();
        assertThat(antibiogramme.versions()).hasSize(2);
    }

    @Test
    void doitNeRetirerQuUneFois() {
        // Arrange
        antibiogramme.retirer(AntibiogrammeFabrique.RECU_LE);

        // Act
        boolean retire = antibiogramme.retirer(AntibiogrammeFabrique.RECU_LE);

        // Assert
        assertThat(retire).isFalse();
        assertThat(antibiogramme.versions()).hasSize(2);
    }

    @Test
    void doitBornerLeNombreDeVersionsAuRetrait() {
        // Arrange
        IntStream.range(1, Antibiogramme.VERSIONS_MAXIMALES).forEach(rang -> antibiogramme.reviser(
                AntibiogrammeFabrique.reception(StatutAntibiogramme.PRELIMINAIRE, AntibiogrammeFabrique.constats(
                        PRELEVEMENT.plusMinutes(rang), AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S)))));

        // Act & Assert
        assertThatExceptionOfType(VersionsEpuisees.class).isThrownBy(() -> antibiogramme.retirer(AntibiogrammeFabrique.RECU_LE));
    }

    @Test
    void doitIgnorerUnRenvoiAuxLignesReordonnees() {
        // Arrange
        antibiogramme.reviser(AntibiogrammeFabrique.reception(StatutAntibiogramme.FINAL, AntibiogrammeFabrique.constats(PRELEVEMENT,
                AntibiogrammeFabrique.sensibilite("PIP-TAZO", Interpretation.S), AntibiogrammeFabrique.sensibilite("VANCO",
                        Interpretation.R))));
        VersionAntibiogramme.Reception reordonnee = AntibiogrammeFabrique.reception(StatutAntibiogramme.FINAL,
                AntibiogrammeFabrique.constats(PRELEVEMENT, AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.R),
                        AntibiogrammeFabrique.sensibilite("PIP-TAZO", Interpretation.S)));

        // Act
        boolean ajoutee = antibiogramme.reviser(reordonnee);

        // Assert
        assertThat(ajoutee).isFalse();
    }

    private static VersionAntibiogramme.Reception finale(Interpretation interpretation) {
        return AntibiogrammeFabrique.reception(StatutAntibiogramme.FINAL, AntibiogrammeFabrique.constats(PRELEVEMENT,
                AntibiogrammeFabrique.sensibilite("PIP-TAZO", interpretation)));
    }
}
