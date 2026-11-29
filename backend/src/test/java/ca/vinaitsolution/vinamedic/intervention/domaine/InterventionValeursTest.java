package ca.vinaitsolution.vinamedic.intervention.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.AlerteDejaTraitee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.CataloguesNonDesignes;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EntreeHistorique;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NatureEntree;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Suivi;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Texte;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Objets valeur et exceptions du module intervention : motifs, bornes, codes stables, aucun texte clinique dans toString(). */
class InterventionValeursTest {

    @Test
    void doitAdmettreUnCodeDeTypeAuMotifDuReferentiel() {
        // Act
        CodeValeur code = CodeValeur.type("PASSAGE_IV-PO.2");

        // Assert
        assertThat(code.code()).isEqualTo("PASSAGE_IV-PO.2");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "desescalade", "-A", "A12345678901234567890123456789012345678901"})
    void doitRefuserUnTypeMalFormeSurSonChamp(String saisi) {
        // Act & Assert
        assertThatThrownBy(() -> CodeValeur.type(saisi)).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst())
                .satisfies(erreur -> assertThat(erreur.champ() + erreur.code()).isEqualTo("type" + CodeValeur.TYPE_INCONNU));
    }

    @Test
    void doitRefuserUnResultatMalFormeSurSonChamp() {
        // Act & Assert
        assertThatThrownBy(() -> CodeValeur.resultat("acceptée")).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().champ()).isEqualTo("resultat");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"bas"})
    void doitRefuserUnCodeMalFormeALaConstruction(String code) {
        // Act & Assert
        assertThatThrownBy(() -> new CodeValeur(code)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRognerUneRecommandationEtTaireSonContenu() {
        // Act
        Texte texte = Texte.recommandation("  Passer à la ceftriaxone  ");

        // Assert
        assertThat(texte.valeur()).isEqualTo("Passer à la ceftriaxone");
        assertThat(texte.toString()).doesNotContain("ceftriaxone").contains("23");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void doitRefuserUneRecommandationVide(String saisi) {
        // Act & Assert
        assertThatThrownBy(() -> Texte.recommandation(saisi)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitBornerLeCommentaireEtLeMotif() {
        // Arrange
        String long2001 = "a".repeat(2001);

        // Act & Assert
        assertThatThrownBy(() -> Texte.commentaire(long2001)).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().code())
                .isEqualTo("intervention.commentaire.invalide");
    }

    @Test
    void doitBornerLeMotifACinqCentsCaracteres() {
        // Act
        Texte motif = Texte.motif("m".repeat(Texte.MOTIF_MAXIMAL));

        // Assert
        assertThat(motif.valeur()).hasSize(500);
        assertThatThrownBy(() -> Texte.motif("m".repeat(501))).isInstanceOf(ValidationEchouee.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " a", "a "})
    void doitRefuserUnTexteVideOuNonRogneALaConstruction(String valeur) {
        // Act & Assert
        assertThatThrownBy(() -> new Texte(valeur)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitExigerLaDateDUnSuivi() {
        // Act & Assert
        assertThatThrownBy(() -> new Suivi(null, new Texte("Joint"), Optional.empty())).isInstanceOf(ValidationEchouee.class)
                .extracting(erreur -> ((ValidationEchouee) erreur).erreurs().getFirst().champ()).isEqualTo("date");
    }

    @Test
    void doitRefuserUnRangNul() {
        // Act & Assert
        assertThatThrownBy(() -> new EntreeHistorique(0, NatureEntree.SUIVI, LocalDate.EPOCH,
                new EntreeHistorique.Ecriture(Instant.EPOCH, new Acteur("a")), new EntreeHistorique.Valeurs(Optional.empty(),
                Optional.empty(), Optional.empty()), Optional.empty())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitPorterDesCodesStables() {
        // Act
        String codes = new InterventionIntrouvable().code() + " " + new CataloguesNonDesignes().code() + " "
                + new AlerteDejaTraitee().code();

        // Assert
        assertThat(codes).isEqualTo("intervention.introuvable intervention.parametres.catalogues-non-designes "
                + "intervention.alerte.deja-traitee");
    }
}
