package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquePrescriptionHorsParametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.NatureAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.contexte;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.prise;
import static org.assertj.core.api.Assertions.assertThat;

/** EF-29 — avertissement d'une prescription hors paramètres, nommant le paramètre franchi ; cas témoins. */
class PolitiquePrescriptionHorsParametresTest {

    private final PolitiquePrescriptionHorsParametres politique = new PolitiquePrescriptionHorsParametres();
    private final Parametres bornes = new Parametres(Map.of("molecules", "MERO", "unite", "G", "doseMax", "2", "doseMin", "0.5",
            "voie", "IV"));

    @Test
    void doitAvertirDUneDoseAuDessusDuMaximumEnNommantLeParametre() {
        // Arrange
        var declencheur = contexte(List.of(prise("MERO", "IV", AUJOURDHUI, "4.000")), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(declencheur, bornes);

        // Assert
        assertThat(motif).contains(new Motif(PolitiquePrescriptionHorsParametres.MOTIF, Map.of("parametre", "doseMax",
                "molecule", "MERO", "dose", "4", "seuil", "2", "unite", "G")));
        assertThat(politique.type().nature()).isEqualTo(NatureAlerte.AVERTISSEMENT);
    }

    @Test
    void doitAvertirDUneDoseAuDessousDuMinimum() {
        // Arrange
        var declencheur = contexte(List.of(prise("MERO", "IV", AUJOURDHUI.minusDays(1), "0.25")), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(declencheur, bornes);

        // Assert
        assertThat(motif).map(Motif::arguments).hasValueSatisfying(arguments -> assertThat(arguments)
                .containsEntry("parametre", "doseMin").containsEntry("dose", "0.25").containsEntry("seuil", "0.5"));
    }

    @Test
    void doitTairePourUneDoseDansLesBornesUneAutreUniteOuUneAutreVoie() {
        // Arrange
        var temoin = contexte(List.of(prise("MERO", "IV", AUJOURDHUI, "2"), prise("MERO", "PO", AUJOURDHUI, "9"),
                new Prise("MERO", "J01DH02", "IV", AUJOURDHUI.atTime(8, 0), new BigDecimal("4000"), "MG")), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(temoin, bornes);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitAvertirToutesVoiesConfonduesSansVoieFixee() {
        // Arrange
        Parametres sansVoie = new Parametres(Map.of("unite", "G", "doseMax", "2"));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(List.of(prise("MERO", "PO", AUJOURDHUI, "3")), List.of()), sansVoie);

        // Assert
        assertThat(motif).map(motifRendu -> motifRendu.arguments().get("parametre")).contains("doseMax");
    }

    @Test
    void doitTaireSousLeMaximumQuandAucunMinimumNEstFixe() {
        // Arrange
        Parametres maximumSeul = new Parametres(Map.of("unite", "G", "doseMax", "2"));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(List.of(prise("MERO", "IV", AUJOURDHUI, "0.1")), List.of()),
                maximumSeul);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitExigerAuMoinsUneDose() {
        // Act
        List<ErreurChamp> erreurs = politique.verifierEnsemble(new Parametres(Map.of("unite", "G")));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("parametres.doseMax", PolitiquePrescriptionHorsParametres.DOSE_ATTENDUE));
    }

    @Test
    void doitRefuserUnMinimumSuperieurAuMaximum() {
        // Act
        List<ErreurChamp> erreurs = politique.verifierEnsemble(new Parametres(Map.of("unite", "G", "doseMax", "1", "doseMin", "2")));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("parametres.doseMin", "decision.parametre.hors-bornes"));
    }

    @Test
    void doitAdmettreUnMinimumSeulOuDesBornesOrdonnees() {
        // Act
        List<ErreurChamp> erreurs = politique.verifierEnsemble(new Parametres(Map.of("unite", "G", "doseMin", "1")));

        // Assert
        assertThat(erreurs).isEmpty();
        assertThat(politique.verifierEnsemble(bornes)).isEmpty();
        assertThat(politique.verifierEnsemble(new Parametres(Map.of("unite", "G", "doseMax", "1")))).isEmpty();
        assertThat(politique.type()).isEqualTo(TypeCritere.PRESCRIPTION_HORS_PARAMETRES);
    }
}
