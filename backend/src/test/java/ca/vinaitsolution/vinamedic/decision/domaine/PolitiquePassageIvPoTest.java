package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquePassageIvPo;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.contexte;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.quotidiennes;
import static org.assertj.core.api.Assertions.assertThat;

/** EF-10 — passage de la voie parentérale à la voie orale : cas déclencheur et cas témoins. */
class PolitiquePassageIvPoTest {

    private final PolitiquePassageIvPo politique = new PolitiquePassageIvPo();
    private final Parametres parametres = new Parametres(Map.of("molecules", "LEVO", "voieParenterale", "IV", "joursMin", "3"));

    @Test
    void doitSuggererLeRelaisOralApresLeNombreDeJoursParenteraux() {
        // Arrange
        var declencheur = contexte(quotidiennes("LEVO", "IV", AUJOURDHUI.minusDays(3), AUJOURDHUI.minusDays(1)), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(declencheur, parametres);

        // Assert
        assertThat(motif).contains(new Motif(PolitiquePassageIvPo.MOTIF, Map.of("molecule", "LEVO", "voie", "IV", "jours", "3")));
    }

    @Test
    void doitTaireAvantLeNombreDeJoursParenteraux() {
        // Arrange
        var temoin = contexte(quotidiennes("LEVO", "IV", AUJOURDHUI.minusDays(1), AUJOURDHUI), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(temoin, parametres);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitTaireQuandLaMoleculeEstDejaDonneeParVoieOrale() {
        // Arrange
        var temoin = contexte(quotidiennes("LEVO", "PO", AUJOURDHUI.minusDays(5), AUJOURDHUI), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(temoin, parametres);

        // Assert
        assertThat(motif).isEmpty();
        assertThat(politique.type()).isEqualTo(TypeCritere.PASSAGE_IV_PO);
        assertThat(politique.parametresPropres()).hasSize(2);
    }
}
