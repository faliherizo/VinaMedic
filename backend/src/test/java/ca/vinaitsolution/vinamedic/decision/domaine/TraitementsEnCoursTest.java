package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.decision.domaine.service.TraitementsEnCours;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.prise;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.quotidiennes;
import static org.assertj.core.api.Assertions.assertThat;

/** Durée des traitements en cours : jours consécutifs jusqu'à hier ou aujourd'hui, interrompus par un jour sans prise. */
class TraitementsEnCoursTest {

    @Test
    void doitRendreLeTraitementEnCoursLePlusLong() {
        // Arrange
        var prises = Stream.concat(quotidiennes("MERO", "IV", AUJOURDHUI.minusDays(4), AUJOURDHUI).stream(),
                quotidiennes("VANCO", "IV", AUJOURDHUI.minusDays(2), AUJOURDHUI.minusDays(1)).stream()).toList();

        // Act
        Optional<TraitementsEnCours.Traitement> traitement = TraitementsEnCours.plusLong(prises, AUJOURDHUI);

        // Assert
        assertThat(traitement).contains(new TraitementsEnCours.Traitement("MERO", 5));
    }

    @Test
    void doitDepartagerDeuxTraitementsDeMemeDureeParLeCodeLePlusPetit() {
        // Arrange
        var prises = List.of(prise("VANCO", AUJOURDHUI), prise("MERO", AUJOURDHUI));

        // Act
        Optional<TraitementsEnCours.Traitement> traitement = TraitementsEnCours.plusLong(prises, AUJOURDHUI);

        // Assert
        assertThat(traitement).contains(new TraitementsEnCours.Traitement("MERO", 1));
    }

    @Test
    void doitIgnorerLesJoursPosterieursEtLesTraitementsTermines() {
        // Arrange
        var prises = List.of(prise("MERO", AUJOURDHUI.plusDays(1)), prise("VANCO", AUJOURDHUI.minusDays(2)));

        // Act
        Optional<TraitementsEnCours.Traitement> traitement = TraitementsEnCours.plusLong(prises, AUJOURDHUI);

        // Assert
        assertThat(traitement).isEmpty();
    }
}
