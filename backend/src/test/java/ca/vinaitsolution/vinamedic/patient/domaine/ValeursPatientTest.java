package ca.vinaitsolution.vinamedic.patient.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.DateNaissance;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.Empreinte;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.MotifConsultation;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.NomPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurMasquee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValeursPatientTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-09");

    @Test
    void doitNormaliserLeNomPourLaRecherche() {
        // Arrange
        NomPatient nom = new NomPatient("  Bélanger-Côté ", "Émilie");

        // Act
        String normalise = nom.nomNormalise();

        // Assert
        assertThat(normalise).isEqualTo("BELANGER-COTE");
        assertThat(nom.nom()).isEqualTo("Bélanger-Côté");
    }

    @Test
    void doitRapporterNomEtPrenomInvalidesEnsemble() {
        // Act & Assert
        assertThatThrownBy(() -> new NomPatient(" ", null)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .extracting(erreur -> ((ErreurChamp) erreur).champ()).containsExactly("nom", "prenom");
    }

    @Test
    void doitRefuserUnNomTropLong() {
        // Act & Assert
        assertThatThrownBy(() -> new NomPatient("N".repeat(101), "Prénom")).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitAccepterUneNaissanceAujourdhui() {
        // Act
        DateNaissance naissance = DateNaissance.au(AUJOURDHUI, AUJOURDHUI);

        // Assert
        assertThat(naissance.valeur()).isEqualTo(AUJOURDHUI);
    }

    @Test
    void doitRefuserUneNaissanceFuture() {
        // Act & Assert
        assertThatThrownBy(() -> DateNaissance.au(AUJOURDHUI.plusDays(1), AUJOURDHUI))
                .isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("dateNaissance", "patient.date-naissance.future"));
    }

    @Test
    void doitExigerLaDateDeNaissance() {
        // Act & Assert
        assertThatThrownBy(() -> DateNaissance.au(null, AUJOURDHUI)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("dateNaissance", "patient.date-naissance.requise"));
    }

    @ParameterizedTest
    @CsvSource({"046454286, 3, ••••••286", "TREJ85041201, 4, ••••••••1201", "AB, 4, •B", "A, 3, •", "123456, 0, ••••••"})
    void doitMasquerSansJamaisMontrerPlusDeLaMoitie(String valeur, int visibles, String attendu) {
        // Act
        String affiche = ValeurMasquee.de(valeur, visibles).afficher();

        // Assert
        assertThat(affiche).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({"0, ''", "4, 123"})
    void doitRefuserUnMasqueIncoherent(int longueur, String suffixe) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ValeurMasquee(longueur, suffixe));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"abc"})
    void doitExigerUnMotifSubstantiel(String texte) {
        // Act & Assert
        assertThatThrownBy(() -> new MotifConsultation(texte)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUnMotifTropLong() {
        // Act & Assert
        assertThatThrownBy(() -> new MotifConsultation("m".repeat(501))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitConserverLeMotifSansEspacesDeBord() {
        // Act
        MotifConsultation motif = new MotifConsultation("  Vérification SI-SPIN  ");

        // Assert
        assertThat(motif.texte()).isEqualTo("Vérification SI-SPIN");
    }

    @Test
    void doitNeJamaisAfficherUneValeurProtegeeDansLesJournaux() {
        // Act
        String journalise = new ValeurChiffree("c2VjcmV0") + " " + new Empreinte("ZW1wcmVpbnRl");

        // Assert
        assertThat(journalise).doesNotContain("c2VjcmV0", "ZW1wcmVpbnRl");
    }
}
