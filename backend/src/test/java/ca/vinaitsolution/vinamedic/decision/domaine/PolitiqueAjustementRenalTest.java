package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueAjustementRenal;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.MesureSuivie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.prise;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * EF-10 — ajustement rénal à revoir (VM-17) : une molécule visée en cours alors que la dernière créatinine récente atteint le seuil
 * déclenche l'alerte ; une valeur sous le seuil, trop ancienne, d'une autre analyse, ou l'absence de prise courante n'alertent pas.
 */
class PolitiqueAjustementRenalTest {

    private final PolitiqueAjustementRenal politique = new PolitiqueAjustementRenal();
    private final Parametres vancomycine = new Parametres(Map.of("molecules", "VANCO", "analyse", "CREAT", "seuil", "120",
            "fenetreJours", "3"));

    private static MesureSuivie creatinine(String valeur, LocalDate jour) {
        return new MesureSuivie("CREAT", new BigDecimal(valeur), "µmol/L", jour.atTime(7, 30));
    }

    private static ContexteUsager contexte(List<Prise> prises, List<MesureSuivie> mesures) {
        return new ContexteUsager(new PatientRef(UUID.randomUUID()), AUJOURDHUI, prises, List.of(), List.of(), mesures);
    }

    @Test
    void doitAlerterSurLaDerniereCreatinineAuSeuilEnNommantMoleculeValeurSeuilEtPrelevement() {
        // Arrange
        ContexteUsager declencheur = contexte(List.of(prise("VANCO", AUJOURDHUI)), List.of(creatinine("88", AUJOURDHUI.minusDays(2)),
                creatinine("120", AUJOURDHUI.minusDays(1))));

        // Act
        Optional<Motif> motif = politique.evaluer(declencheur, vancomycine);

        // Assert
        assertThat(motif).contains(new Motif(PolitiqueAjustementRenal.MOTIF, Map.of("molecule", "VANCO", "valeur", "120",
                "unite", "µmol/L", "seuil", "120", "preleveLe", AUJOURDHUI.minusDays(1).toString())));
    }

    /** Cas témoins : aucun ne doit produire d'alerte. */
    static Stream<Arguments> temoins() {
        LocalDate hier = AUJOURDHUI.minusDays(1);
        return Stream.of(
                Arguments.of("dernière valeur sous le seuil", List.of(prise("VANCO", AUJOURDHUI)),
                        List.of(creatinine("150", AUJOURDHUI.minusDays(2)), creatinine("119.9", hier))),
                Arguments.of("mesure hors de la fenêtre", List.of(prise("VANCO", AUJOURDHUI)), List.of(creatinine("200", AUJOURDHUI.minusDays(4)))),
                Arguments.of("mesure datée après le jour évalué", List.of(prise("VANCO", AUJOURDHUI)),
                        List.of(creatinine("200", AUJOURDHUI.plusDays(1)))),
                Arguments.of("autre analyse", List.of(prise("VANCO", AUJOURDHUI)),
                        List.of(new MesureSuivie("CRP", new BigDecimal("200"), "mg/L", hier.atTime(7, 0)))),
                Arguments.of("prise terminée avant hier", List.of(prise("VANCO", AUJOURDHUI.minusDays(2))), List.of(creatinine("200", hier))),
                Arguments.of("molécule non visée", List.of(prise("MERO", AUJOURDHUI)), List.of(creatinine("200", hier))),
                Arguments.of("aucune mesure", List.of(prise("VANCO", AUJOURDHUI)), List.of()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("temoins")
    void doitTairePourUnCasTemoin(String cas, List<Prise> prises, List<MesureSuivie> mesures) {
        // Act
        Optional<Motif> motif = politique.evaluer(contexte(prises, mesures), vancomycine);

        // Assert
        assertThat(motif).as(cas).isEmpty();
    }

    @Test
    void doitExigerAnalyseSeuilEtFenetreParmiSesParametres() {
        // Act
        List<String> noms = politique.parametresPropres().stream().map(definition -> definition.nom()).toList();

        // Assert
        assertThat(noms).containsExactly("analyse", "seuil", "fenetreJours");
        assertThat(politique.type()).isEqualTo(TypeCritere.AJUSTEMENT_RENAL);
    }
}
