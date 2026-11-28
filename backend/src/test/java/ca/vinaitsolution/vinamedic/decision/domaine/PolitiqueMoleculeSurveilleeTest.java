package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueMoleculeSurveillee;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.contexte;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.prise;
import static org.assertj.core.api.Assertions.assertThat;

/** EF-10, EF-24 — molécule sous surveillance prescrite : cas déclencheur et cas témoins. */
class PolitiqueMoleculeSurveilleeTest {

    private final PolitiqueMoleculeSurveillee politique = new PolitiqueMoleculeSurveillee();
    private final Parametres deuxJours = new Parametres(Map.of("fenetreJours", "2"));

    @Test
    void doitNommerChaqueMoleculeSurveilleeAdministreeDansLaFenetre() {
        // Arrange
        var declencheur = contexte(List.of(prise("VANCO", AUJOURDHUI), prise("MERO", AUJOURDHUI.minusDays(1)),
                prise("MERO", AUJOURDHUI)), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(declencheur, deuxJours);

        // Assert
        assertThat(motif).contains(new Motif(PolitiqueMoleculeSurveillee.MOTIF, Map.of("molecules", "MERO, VANCO")));
    }

    @Test
    void doitTairePourUneAdministrationAnterieureALaFenetre() {
        // Arrange
        var temoin = contexte(List.of(prise("MERO", AUJOURDHUI.minusDays(2))), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(temoin, deuxJours);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitIgnorerUneAdministrationPosterieureAuJourDEvaluation() {
        // Arrange
        var temoin = contexte(List.of(prise("MERO", AUJOURDHUI.plusDays(1))), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(temoin, deuxJours);

        // Assert
        assertThat(motif).isEmpty();
        assertThat(politique.type()).isEqualTo(TypeCritere.MOLECULE_SURVEILLEE);
        assertThat(politique.parametresPropres()).hasSize(1);
    }
}
