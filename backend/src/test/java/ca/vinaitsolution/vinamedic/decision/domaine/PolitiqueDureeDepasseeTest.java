package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueDureeDepassee;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.contexte;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.quotidiennes;
import static org.assertj.core.api.Assertions.assertThat;

/** EF-10 — durée de traitement dépassée : cas déclencheur (alerte et motif) et cas témoins (aucune alerte). */
class PolitiqueDureeDepasseeTest {

    private final PolitiqueDureeDepassee politique = new PolitiqueDureeDepassee();
    private final Parametres septJours = new Parametres(Map.of("dureeMaxJours", "7"));

    @Test
    void doitAlerterSurUnTraitementEnCoursAuDelaDuSeuilEnNommantMoleculeDureeEtSeuil() {
        // Arrange
        ContexteUsager declencheur = contexte(quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(7), AUJOURDHUI), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(declencheur, septJours);

        // Assert
        assertThat(motif).contains(new Motif(PolitiqueDureeDepassee.MOTIF, Map.of("molecule", "MERO", "jours", "8", "seuil", "7")));
    }

    @Test
    void doitTairePourUnTraitementQuiNAtteintPasLeSeuil() {
        // Arrange
        ContexteUsager temoin = contexte(quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(6), AUJOURDHUI), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(temoin, septJours);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitTairePourUnTraitementTermineAvantHier() {
        // Arrange
        ContexteUsager temoin = contexte(quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(20), AUJOURDHUI.minusDays(2)), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(temoin, septJours);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitCompterLeTraitementDepuisSaDerniereInterruption() {
        // Arrange
        ContexteUsager temoin = contexte(Stream.concat(quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(20),
                AUJOURDHUI.minusDays(8)).stream(), quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(3), AUJOURDHUI).stream())
                .toList(), List.of());

        // Act
        Optional<Motif> motif = politique.evaluer(temoin, septJours);

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitNeViserQueLaClasseAtcDesParametres() {
        // Arrange
        List<Prise> autreClasse = AUJOURDHUI.minusDays(9).datesUntil(AUJOURDHUI.plusDays(1))
                .map(jour -> new Prise("CEFTRI", "J01DD04", "IV", jour.atTime(8, 0), BigDecimal.ONE, "G")).toList();
        Parametres carbapenemes = new Parametres(Map.of("dureeMaxJours", "7", "classesAtc", "J01DH"));

        // Act
        Optional<Motif> motif = politique.evaluer(contexte(autreClasse, List.of()), carbapenemes);

        // Assert
        assertThat(motif).isEmpty();
        assertThat(politique.type()).isEqualTo(TypeCritere.DUREE_DEPASSEE);
        assertThat(politique.verifierEnsemble(septJours)).isEmpty();
    }
}
