package ca.vinaitsolution.vinamedic.pharmacie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddDejaDefinie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DejaSousSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HorsSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DateEffet;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Agrégat Antimicrobien (VM-01) : DDD datées sans effacement (EF-19), surveillance datée (EF-24), description (EF-02), aucune
 * saisie antérieure à aujourd'hui (ADR 0041).
 */
class AntimicrobienTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final VoieAdministration IV = new VoieAdministration("IV");
    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-02-01");
    private static final LocalDate RETRAIT = LocalDate.parse("2026-05-01");

    private static Antimicrobien surveille() {
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(AUJOURDHUI, AUJOURDHUI);
        return antimicrobien;
    }

    private static Antimicrobien retire() {
        Antimicrobien antimicrobien = surveille();
        antimicrobien.retirerDeLaSurveillance(RETRAIT, AUJOURDHUI);
        return antimicrobien;
    }

    private static ErreurChamp surLaDate(String code) {
        return new ErreurChamp(DateEffet.CHAMP, code);
    }

    @Test
    void doitNaitreSansHistoriqueALaVersionInitiale() {
        // Act
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "VANCO");

        // Assert
        assertThat(antimicrobien.historique()).isEqualTo(Antimicrobien.Historique.VIDE);
        assertThat(antimicrobien.version()).isZero();
        assertThat(antimicrobien.estSousSurveillanceLe(AUJOURDHUI)).isFalse();
        assertThat(antimicrobien.locataire()).isEqualTo(LOCATAIRE);
        assertThat(antimicrobien.id()).isEqualTo(antimicrobien.identite().id());
    }

    @Test
    void doitChangerSaDescriptionSansChangerSonCode() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "VANCO");
        Antimicrobien.Description nouvelle = AntimicrobienFabrique.description("VAN", "J01XA01");

        // Act
        antimicrobien.decrire(nouvelle);

        // Assert
        assertThat(antimicrobien.description()).isEqualTo(nouvelle);
        assertThat(antimicrobien.identite().code().valeur()).isEqualTo("VANCO");
    }

    @Test
    void doitGarderLaDddEnVigueurAvantUneRevisionFuture() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "PIP-TAZO");
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "14", AUJOURDHUI), AUJOURDHUI);

        // Act
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "12.5", RETRAIT), AUJOURDHUI);

        // Assert
        assertThat(antimicrobien.historique().ddd()).hasSize(2);
        assertThat(antimicrobien.dddEnVigueurLe(IV, RETRAIT.minusDays(1))).get()
                .extracting(reference -> reference.quantite().valeur().toPlainString()).isEqualTo("14");
        assertThat(antimicrobien.dddEnVigueurLe(IV, RETRAIT)).get()
                .extracting(reference -> reference.quantite().valeur().toPlainString()).isEqualTo("12.5");
    }

    @Test
    void doitRefuserUneDddDateeAvantAujourdhui() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "PIP-TAZO");
        DddReference passee = AntimicrobienFabrique.ddd("IV", "14", AUJOURDHUI.minusDays(1));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> antimicrobien.definirDdd(passee, AUJOURDHUI))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.PASSEE)));
    }

    @Test
    void doitRefuserDeuxDddDeLaMemeVoieALaMemeDate() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "PIP-TAZO");
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "14", AUJOURDHUI), AUJOURDHUI);
        DddReference doublon = AntimicrobienFabrique.ddd("IV", "16", AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(DddDejaDefinie.class).isThrownBy(() -> antimicrobien.definirDdd(doublon, AUJOURDHUI));
    }

    @ParameterizedTest(name = "voie {0} le {1} : aucune DDD")
    @CsvSource({"IV,2018-12-31", "SC,2026-06-30"})
    void doitNeRendreAucuneDddAvantLaPremiereOuPourUneAutreVoie(String voie, LocalDate jour) {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(LOCATAIRE, "PIP-TAZO");

        // Act
        Optional<DddReference> ddd = antimicrobien.dddEnVigueurLe(new VoieAdministration(voie), jour);

        // Assert
        assertThat(ddd).isEmpty();
    }

    @Test
    void doitPlacerSousSurveillanceAPartirDeLaDateEtRendreLaPeriode() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act
        PeriodeSurveillance ouverte = antimicrobien.placerSousSurveillance(AUJOURDHUI, AUJOURDHUI);

        // Assert
        assertThat(ouverte).isEqualTo(PeriodeSurveillance.ouverteLe(AUJOURDHUI));
        assertThat(antimicrobien.historique().surveillances()).containsExactly(ouverte);
        assertThat(antimicrobien.estSousSurveillanceLe(AUJOURDHUI.minusDays(1))).isFalse();
        assertThat(antimicrobien.estSousSurveillanceLe(AUJOURDHUI)).isTrue();
    }

    @Test
    void doitRefuserUneMiseSousSurveillanceAvantAujourdhui() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(AUJOURDHUI.minusDays(1), AUJOURDHUI))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.PASSEE)));
    }

    @Test
    void doitCesserDEtreSurveilleeALaDateDeRetraitSansEffacerLaPeriode() {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act
        PeriodeSurveillance close = antimicrobien.retirerDeLaSurveillance(RETRAIT, AUJOURDHUI);

        // Assert
        assertThat(close).isEqualTo(new PeriodeSurveillance(AUJOURDHUI, Optional.of(RETRAIT)));
        assertThat(antimicrobien.historique().surveillances()).containsExactly(close);
        assertThat(antimicrobien.estSousSurveillanceLe(RETRAIT.minusDays(1))).isTrue();
        assertThat(antimicrobien.estSousSurveillanceLe(RETRAIT)).isFalse();
    }

    @Test
    void doitRouvrirUneSurveillanceLeJourDuRetraitEtGarderLesDeuxPeriodes() {
        // Arrange
        Antimicrobien antimicrobien = retire();

        // Act
        antimicrobien.placerSousSurveillance(RETRAIT, AUJOURDHUI);

        // Assert
        assertThat(antimicrobien.historique().surveillances()).hasSize(2);
        assertThat(antimicrobien.estSousSurveillanceLe(RETRAIT)).isTrue();
    }

    @Test
    void doitRefuserUneSecondeSurveillanceEnCours() {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act & Assert
        assertThatExceptionOfType(DejaSousSurveillance.class)
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(AUJOURDHUI.plusDays(10), AUJOURDHUI));
    }

    @Test
    void doitRefuserUneSurveillanceQuiChevaucheraitLaPeriodeClose() {
        // Arrange
        Antimicrobien antimicrobien = retire();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(RETRAIT.minusDays(1), AUJOURDHUI))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        surLaDate(Antimicrobien.DATE_SURVEILLANCE_INVALIDE)));
    }

    @Test
    void doitRefuserUnRetraitSansSurveillance() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act & Assert
        assertThatExceptionOfType(HorsSurveillance.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(RETRAIT, AUJOURDHUI));
    }

    @Test
    void doitRefuserUnSecondRetrait() {
        // Arrange
        Antimicrobien antimicrobien = retire();

        // Act & Assert
        assertThatExceptionOfType(HorsSurveillance.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(RETRAIT.plusDays(1), AUJOURDHUI));
    }

    @ParameterizedTest(name = "retrait le {0}, période ouverte le 2026-02-01")
    @CsvSource({"2026-02-01", "2026-01-31"})
    void doitExigerUnRetraitPosterieurAuDebutDeLaPeriode(LocalDate fin) {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(fin, fin))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        surLaDate(Antimicrobien.DATE_SURVEILLANCE_INVALIDE)));
    }

    @Test
    void doitRefuserUnRetraitAvantAujourdhui() {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(RETRAIT, RETRAIT.plusDays(1)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.PASSEE)));
    }

    @ParameterizedTest
    @NullSource
    void doitExigerLaDateDeMiseSousSurveillance(LocalDate date) {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> antimicrobien.placerSousSurveillance(date, AUJOURDHUI))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.REQUISE)));
    }

    @ParameterizedTest
    @NullSource
    void doitExigerLaDateDeRetrait(LocalDate date) {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(date, AUJOURDHUI))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.REQUISE)));
    }

    @Test
    void doitReconstituerLesPeriodesDansLOrdreChronologiqueALaVersionLue() {
        // Arrange
        PeriodeSurveillance recente = PeriodeSurveillance.ouverteLe(LocalDate.parse("2026-03-01"));
        PeriodeSurveillance ancienne = new PeriodeSurveillance(LocalDate.parse("2024-01-01"),
                Optional.of(LocalDate.parse("2025-01-01")));
        Antimicrobien source = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "VANCO");

        // Act
        Antimicrobien reconstitue = new Antimicrobien(source.identite(), source.description(),
                new Antimicrobien.Historique(List.of(), List.of(recente, ancienne)), 7);

        // Assert
        assertThat(reconstitue.historique().surveillances()).containsExactly(ancienne, recente);
        assertThat(reconstitue.version()).isEqualTo(7);
    }
}
