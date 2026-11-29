package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueProphylaxieChoix;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueProphylaxieMoment;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueProphylaxieProlongee;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiquesProphylaxie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.INCISION;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.acte;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.contexte;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.parametres;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * VM-11 CA-1, CA-5 : registre des stratégies d'antibioprophylaxie, paramètres communs et propres validés par le registre du
 * dépistage (400 nommant le paramètre), chirurgies jugées dans la fenêtre, la plus récente non conforme nommée.
 */
class PolitiquesProphylaxieTest {

    private final PolitiquesProphylaxie registre = PolitiquesProphylaxie.livrees();
    private final PolitiquesDepistage depistage = PolitiquesDepistage.livrees();

    @Test
    void doitEnregistrerLesTroisStrategiesAuRegistreDuDepistage() {
        // Arrange
        List<TypeCritere> attendus = List.of(TypeCritere.PROPHYLAXIE_CHOIX, TypeCritere.PROPHYLAXIE_MOMENT,
                TypeCritere.PROPHYLAXIE_PROLONGEE);

        // Act
        List<TypeCritere> enregistres = depistage.toutes().stream().map(politique -> politique.type()).toList();

        // Assert
        assertThat(enregistres).containsAll(attendus);
        assertThat(registre.toutes()).extracting(PolitiqueProphylaxie::type).containsExactlyElementsOf(attendus);
        assertThat(attendus).allSatisfy(type -> assertThat(depistage.politique(type).type().nature().name()).isEqualTo("ALERTE"));
    }

    @Test
    void doitNeRendreAucuneStrategieDeProphylaxiePourUnAutreCritere() {
        // Arrange
        TypeCritere duree = TypeCritere.DUREE_DEPASSEE;

        // Act
        Optional<PolitiqueProphylaxie> politique = registre.politique(duree);

        // Assert
        assertThat(politique).isEmpty();
        assertThat(registre.politique(TypeCritere.PROPHYLAXIE_MOMENT)).isPresent();
    }

    @Test
    void doitTirerLesStrategiesDeProphylaxieDuRegistreDuDepistage() {
        // Arrange
        PolitiquesDepistage source = PolitiquesDepistage.livrees();

        // Act
        PolitiquesProphylaxie extraites = PolitiquesProphylaxie.parmi(source);

        // Assert
        assertThat(extraites.toutes()).extracting(PolitiqueProphylaxie::type).containsExactly(TypeCritere.PROPHYLAXIE_CHOIX,
                TypeCritere.PROPHYLAXIE_MOMENT, TypeCritere.PROPHYLAXIE_PROLONGEE);
        assertThat(extraites.toutes()).allSatisfy(politique -> assertThat(source.politique(politique.type())).isSameAs(politique));
    }

    @Test
    void doitRefuserUneStrategieEnregistreeDeuxFois() {
        // Arrange
        List<PolitiqueProphylaxie> doublon = List.of(new PolitiqueProphylaxieChoix(), new PolitiqueProphylaxieChoix());

        // Act & Assert
        assertThatThrownBy(() -> new PolitiquesProphylaxie(doublon)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("PROPHYLAXIE_CHOIX");
    }

    @Test
    void doitDeclarerLesParametresCommunsPuisPropres() {
        // Arrange
        PolitiqueProphylaxie moment = new PolitiqueProphylaxieMoment();

        // Act
        List<DefinitionParametre> definitions = depistage.parametres(TypeCritere.PROPHYLAXIE_MOMENT);

        // Assert
        assertThat(definitions).extracting(DefinitionParametre::nom).containsExactly("molecules", "classesAtc", "typesChirurgie",
                "fenetreJours", "minutesAvantMax");
        assertThat(moment.parametresPropres()).extracting(DefinitionParametre::estObligatoire).containsExactly(false, true, true);
    }

    @Test
    void doitNommerChaqueParametreAbsentOuHorsBornes() {
        // Arrange
        Parametres parametres = new Parametres(Map.of("fenetreJours", "31", "dureeMaxHeures", "0"));

        // Act & Assert
        assertThatThrownBy(() -> depistage.valider(TypeCritere.PROPHYLAXIE_PROLONGEE, parametres))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .extracting(e -> e.champ() + "=" + e.code()).containsExactlyInAnyOrder(
                                "parametres.fenetreJours=" + DefinitionParametre.HORS_BORNES,
                                "parametres.dureeMaxHeures=" + DefinitionParametre.HORS_BORNES));
    }

    @Test
    void doitExigerLesMoleculesRecommandeesDuChoix() {
        // Arrange
        Parametres parametres = parametres();

        // Act & Assert
        assertThatThrownBy(() -> depistage.valider(TypeCritere.PROPHYLAXIE_CHOIX, parametres))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs())
                        .extracting(e -> e.champ()).containsExactly("parametres.moleculesRecommandees"));
    }

    @Test
    void doitNommerLaChirurgieLaPlusRecenteNonConformeDeLaFenetre() {
        // Arrange
        var ancienne = acte("COLORECTALE", INCISION.minusDays(3));
        var recente = acte();
        var horsFenetre = acte("CESARIENNE", INCISION.minusDays(20));
        var contexte = contexte(List.of(), List.of(ancienne, horsFenetre, recente));

        // Act
        Optional<Motif> motif = new PolitiqueProphylaxieMoment().evaluer(contexte, parametres("minutesAvantMax", "60"));

        // Assert
        assertThat(motif).hasValueSatisfying(m -> {
            assertThat(m.code()).isEqualTo(PolitiqueProphylaxieMoment.ABSENTE);
            assertThat(m.arguments()).containsEntry("typeChirurgie", "ORTHO-PTH").containsEntry("incision",
                    recente.incisionLe().toLocalDate() + "T08:00");
        });
    }

    @Test
    void doitIgnorerLesTypesNonVisesEtLesChirurgiesFutures() {
        // Arrange
        var visee = acte("COLORECTALE", INCISION);
        var future = acte("ORTHO-PTH", AUJOURDHUI.plusDays(1)
                .atTime(8, 0));
        var contexte = contexte(List.of(), List.of(visee, future));

        // Act
        Optional<Motif> motif = new PolitiqueProphylaxieProlongee().evaluer(contexte, parametres("dureeMaxHeures", "24",
                "typesChirurgie", "ORTHO-PTH"));

        // Assert
        assertThat(motif).isEmpty();
    }
}
