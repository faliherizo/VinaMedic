package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueProphylaxieChoix;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueProphylaxieMoment;
import ca.vinaitsolution.vinamedic.decision.domaine.politique.PolitiqueProphylaxieProlongee;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Conformite;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Jugement;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import org.junit.jupiter.api.Test;

import java.util.List;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.FIN;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.INCISION;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.acte;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.contexte;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.parametres;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.prise;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * VM-11 CA-2 à CA-4 (EF-28) : choix, moment (avant l'incision) et durée (après la fin) jugés sur les doses de chaque chirurgie ;
 * pour chaque critère un cas déclencheur nomme son motif, un témoin est conforme, l'absence de doses est sans objet.
 */
class PolitiquesCriteresProphylaxieTest {

    private final ActeChirurgical acte = acte();

    private Jugement choix(List<Prise> prises) {
        ContexteUsager contexte = contexte(prises, List.of(acte));
        return new PolitiqueProphylaxieChoix().juger(contexte, acte, parametres("moleculesRecommandees", "CEFAZ, CLINDA"));
    }

    private Jugement moment(List<Prise> prises) {
        return new PolitiqueProphylaxieMoment().juger(contexte(prises, List.of(acte)), acte, parametres("minutesAvantMax", "60"));
    }

    private Jugement prolongee(List<Prise> prises, List<ActeChirurgical> actes) {
        return new PolitiqueProphylaxieProlongee().juger(contexte(prises, actes), acte, parametres("dureeMaxHeures", "24"));
    }

    @Test
    void doitJugerNonConformeUneInductionParUneMoleculeNonRecommandee() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", INCISION.minusMinutes(30)), prise("VANCO", INCISION.minusMinutes(20)));

        // Act
        Jugement jugement = choix(prises);

        // Assert
        assertThat(jugement.conformite()).isEqualTo(Conformite.NON_CONFORME);
        assertThat(jugement.motif()).hasValueSatisfying(motif -> {
            assertThat(motif.code()).isEqualTo(PolitiqueProphylaxieChoix.MOTIF);
            assertThat(motif.arguments()).containsEntry("molecule", "VANCO").containsEntry("typeChirurgie", "ORTHO-PTH");
        });
    }

    @Test
    void doitJugerConformeUneInductionRecommandeeEtIgnorerUnTraitementAnterieur() {
        // Arrange
        List<Prise> prises = List.of(prise("VANCO", INCISION.minusHours(30)), prise("CEFAZ", INCISION.minusMinutes(30)));

        // Act
        Jugement jugement = choix(prises);

        // Assert
        assertThat(jugement).isEqualTo(Jugement.CONFORME);
    }

    @Test
    void doitTenirLeChoixSansObjetSansDoseDInduction() {
        // Arrange
        List<Prise> prises = List.of(prise("VANCO", FIN.plusHours(3)));

        // Act
        Jugement jugement = choix(prises);

        // Assert
        assertThat(jugement).isEqualTo(Jugement.SANS_OBJET);
    }

    @Test
    void doitJugerTardiveUnePremiereDoseApresLIncision() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", INCISION.plusMinutes(15)));

        // Act
        Jugement jugement = moment(prises);

        // Assert
        assertThat(jugement.motif()).hasValueSatisfying(motif -> {
            assertThat(motif.code()).isEqualTo(PolitiqueProphylaxieMoment.TARDIVE);
            assertThat(motif.arguments()).containsEntry("minutes", "15").containsEntry("molecule", "CEFAZ")
                    .doesNotContainKey("seuil");
        });
    }

    @Test
    void doitJugerPrecoceUnePremiereDoseAuDelaDuSeuil() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", INCISION.minusMinutes(90)), prise("CEFAZ", INCISION.minusMinutes(10)));

        // Act
        Jugement jugement = moment(prises);

        // Assert
        assertThat(jugement.motif()).hasValueSatisfying(motif -> {
            assertThat(motif.code()).isEqualTo(PolitiqueProphylaxieMoment.PRECOCE);
            assertThat(motif.arguments()).containsEntry("minutes", "90").containsEntry("seuil", "60");
        });
    }

    @Test
    void doitJugerConformeUnePremiereDoseAuSeuil() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", INCISION.minusMinutes(60)));

        // Act
        Jugement jugement = moment(prises);

        // Assert
        assertThat(jugement).isEqualTo(Jugement.CONFORME);
    }

    @Test
    void doitJugerAbsenteUneProphylaxieSansDoseAvantLaFin() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", FIN.plusMinutes(1)));

        // Act
        Jugement jugement = moment(prises);

        // Assert
        assertThat(jugement.motif()).hasValueSatisfying(motif -> assertThat(motif.code())
                .isEqualTo(PolitiqueProphylaxieMoment.ABSENTE));
    }

    @Test
    void doitAttendreLeLendemainDeLaFinPourJugerUneProphylaxieAbsente() {
        // Arrange
        ActeChirurgical duJour = acte("ORTHO-PTH", AUJOURDHUI.atTime(7, 0));

        // Act
        Jugement jugement = new PolitiqueProphylaxieMoment().juger(contexte(List.of(), List.of(duJour)), duJour,
                parametres("minutesAvantMax", "60"));

        // Assert
        assertThat(jugement).isEqualTo(Jugement.SANS_OBJET);
    }

    @Test
    void doitJugerProlongeeUneDoseAuDelaDuSeuilApresLaFin() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", INCISION.minusMinutes(30)), prise("CEFAZ", FIN.plusHours(8)),
                prise("CEFAZ", FIN.plusHours(30)), prise("CLINDA", FIN.plusHours(36)));

        // Act
        Jugement jugement = prolongee(prises, List.of(acte));

        // Assert
        assertThat(jugement.motif()).hasValueSatisfying(motif -> {
            assertThat(motif.code()).isEqualTo(PolitiqueProphylaxieProlongee.MOTIF);
            assertThat(motif.arguments()).containsEntry("molecule", "CLINDA").containsEntry("heures", "36")
                    .containsEntry("seuil", "24");
        });
    }

    @Test
    void doitJugerConformeUneDerniereDoseDansLeDelai() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", INCISION.minusMinutes(30)), prise("CEFAZ", FIN.plusHours(24)));

        // Act
        Jugement jugement = prolongee(prises, List.of(acte));

        // Assert
        assertThat(jugement).isEqualTo(Jugement.CONFORME);
    }

    @Test
    void doitJugerConformeUneSeuleDosePostoperatoire() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", FIN.plusHours(2)));

        // Act
        Jugement jugement = prolongee(prises, List.of(acte));

        // Assert
        assertThat(jugement).isEqualTo(Jugement.CONFORME);
    }

    @Test
    void doitArreterLesDosesDUneChirurgieALExamenDeLaSuivante() {
        // Arrange
        ActeChirurgical suivante = acte("COLORECTALE", FIN.plusHours(60));
        List<Prise> prises = List.of(prise("CEFAZ", INCISION.minusMinutes(30)), prise("CEFAZ", suivante.incisionLe().minusHours(1)));

        // Act
        Jugement jugement = prolongee(prises, List.of(acte, suivante));

        // Assert
        assertThat(jugement).isEqualTo(Jugement.CONFORME);
    }

    @Test
    void doitTenirLaDureeSansObjetSansAucuneDose() {
        // Arrange
        List<Prise> prises = List.of(prise("CEFAZ", INCISION.minusHours(30)));

        // Act
        Jugement jugement = prolongee(prises, List.of(acte));

        // Assert
        assertThat(jugement).isEqualTo(Jugement.SANS_OBJET);
    }

    @Test
    void doitTenirSansObjetUneChirurgieDUnTypeNonVise() {
        // Arrange
        ContexteUsager contexte = contexte(List.of(), List.of(acte));

        // Act
        Jugement jugement = new PolitiqueProphylaxieMoment().juger(contexte, acte, parametres("minutesAvantMax", "60",
                "typesChirurgie", "CESARIENNE"));

        // Assert
        assertThat(jugement).isEqualTo(Jugement.SANS_OBJET);
    }
}
