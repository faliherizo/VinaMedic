package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.BilanConformite;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Conformite;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Jugement;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.INCISION;
import static ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieFabrique.prise;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** VM-11 : objets valeur de l'antibioprophylaxie (chirurgie jugée, jugement, bilan et taux de conformité, prise à l'heure). */
class ProphylaxieValeursTest {

    @Test
    void doitRefuserUneChirurgieQuiNeFinitPasApresSonIncision() {
        // Arrange
        ChirurgieId id = new ChirurgieId(UUID.randomUUID());

        // Act & Assert
        assertThatThrownBy(() -> new ActeChirurgical(id, "ORTHO-PTH", INCISION, INCISION)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitReserverLeMotifAuJugementNonConforme() {
        // Arrange
        Optional<Motif> motif = Optional.of(new Motif("decision.motif.prophylaxie-absente", Map.of()));

        // Act & Assert
        assertThatThrownBy(() -> new Jugement(Conformite.CONFORME, motif)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitExigerUnMotifDuJugementNonConforme() {
        // Arrange
        Optional<Motif> aucun = Optional.empty();

        // Act & Assert
        assertThatThrownBy(() -> new Jugement(Conformite.NON_CONFORME, aucun)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitCompterChaqueConformiteEtCalculerLeTauxAuDixieme() {
        // Arrange
        BilanConformite bilan = BilanConformite.VIDE.avec(Conformite.CONFORME).avec(Conformite.CONFORME)
                .avec(Conformite.NON_CONFORME).avec(Conformite.SANS_OBJET);

        // Act
        Optional<BigDecimal> taux = bilan.taux();

        // Assert
        assertThat(taux).contains(new BigDecimal("66.7"));
        assertThat(bilan).isEqualTo(new BilanConformite(2, 1, 1));
        assertThat(bilan.jugees()).isEqualTo(3);
    }

    @Test
    void doitNeRendreAucunTauxSansChirurgieJugee() {
        // Arrange
        BilanConformite bilan = BilanConformite.VIDE.avec(Conformite.SANS_OBJET);

        // Act
        Optional<BigDecimal> taux = bilan.taux();

        // Assert
        assertThat(taux).isEmpty();
    }

    @ParameterizedTest(name = "{0}, {1}, {2}")
    @CsvSource({"-1,0,0", "0,-1,0", "0,0,-1"})
    void doitRefuserUnCompteNegatif(int conformes, int nonConformes, int sansObjet) {
        // Act & Assert
        assertThatThrownBy(() -> new BilanConformite(conformes, nonConformes, sansObjet))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitDonnerLeJourDUnePriseEtUnContexteSansChirurgie() {
        // Arrange
        Prise prise = prise("CEFAZ", INCISION);

        // Act
        ContexteUsager contexte = new ContexteUsager(new PatientRef(UUID.randomUUID()), AUJOURDHUI, List.of(prise), List.of());

        // Assert
        assertThat(contexte.actes()).isEmpty();
        assertThat(contexte.prises()).singleElement().extracting(Prise::jour).isEqualTo(INCISION.toLocalDate());
    }
}
