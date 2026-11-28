package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueDesescalade;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ResultatAntibiogramme;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.contexte;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.prise;
import static org.assertj.core.api.Assertions.assertThat;

/** EF-10 — désescalade possible au vu de l'antibiogramme : cas déclencheur et cas témoins. */
class PolitiqueDesescaladeTest {

    private static final LocalDateTime HIER = AUJOURDHUI.minusDays(1).atTime(8, 0);

    private final PolitiqueDesescalade politique = new PolitiqueDesescalade();
    private final Parametres parametres = new Parametres(Map.of("molecules", "PIP-TAZO,CEFTRI", "alternatives", "CEFTRI,AMOX",
            "fenetreJours", "7"));

    private static ResultatAntibiogramme antibiogramme(LocalDateTime preleveLe, String statut, Map<String, String> lignes) {
        return new ResultatAntibiogramme(preleveLe, statut, lignes);
    }

    @Test
    void doitSuggererLaPremiereAlternativeSensibleDuPlusRecentAntibiogrammeDefinitif() {
        // Arrange
        List<ResultatAntibiogramme> antibiogrammes = List.of(antibiogramme(HIER.minusDays(3), "FINAL", Map.of("AMOX", "S")),
                antibiogramme(HIER, "FINAL", Map.of("CEFTRI", "S", "AMOX", "S", "PIP-TAZO", "S")));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(List.of(prise("PIP-TAZO", AUJOURDHUI)), antibiogrammes), parametres);

        // Assert
        assertThat(motif).contains(new Motif(PolitiqueDesescalade.MOTIF, Map.of("molecule", "PIP-TAZO", "alternative", "CEFTRI")));
    }

    @Test
    void doitTaireSansAlternativeSensible() {
        // Arrange
        List<ResultatAntibiogramme> antibiogrammes = List.of(antibiogramme(HIER, "CORRIGE", Map.of("CEFTRI", "R", "AMOX", "I")));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(List.of(prise("PIP-TAZO", AUJOURDHUI)), antibiogrammes), parametres);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitTaireSurUnAntibiogrammePreliminaire() {
        // Arrange
        List<ResultatAntibiogramme> antibiogrammes = List.of(antibiogramme(HIER, "PRELIMINAIRE", Map.of("CEFTRI", "S")));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(List.of(prise("PIP-TAZO", AUJOURDHUI)), antibiogrammes), parametres);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitTaireSurUnAntibiogrammeHorsDeLaFenetre() {
        // Arrange
        List<ResultatAntibiogramme> antibiogrammes = List.of(antibiogramme(AUJOURDHUI.minusDays(8).atTime(23, 0), "FINAL",
                Map.of("CEFTRI", "S")));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(List.of(prise("PIP-TAZO", AUJOURDHUI)), antibiogrammes), parametres);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitTaireQuandLeTraitementCourantEstDejaUneAlternative() {
        // Arrange
        List<ResultatAntibiogramme> antibiogrammes = List.of(antibiogramme(HIER, "FINAL", Map.of("CEFTRI", "S")));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(List.of(prise("CEFTRI", AUJOURDHUI)), antibiogrammes), parametres);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitTaireSansTraitementCourant() {
        // Arrange
        List<ResultatAntibiogramme> antibiogrammes = List.of(antibiogramme(HIER, "FINAL", Map.of("CEFTRI", "S")));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(List.of(prise("PIP-TAZO", AUJOURDHUI.minusDays(2))), antibiogrammes),
                parametres);

        // Assert
        assertThat(motif).isEmpty();
        assertThat(politique.type()).isEqualTo(TypeCritere.DESESCALADE_POSSIBLE);
        assertThat(politique.parametresPropres()).hasSize(2);
    }
}
