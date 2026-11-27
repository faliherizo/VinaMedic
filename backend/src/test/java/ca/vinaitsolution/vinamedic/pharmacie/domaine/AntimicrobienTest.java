package ca.vinaitsolution.vinamedic.pharmacie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddDejaDefinie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DejaSousSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HorsSurveillance;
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

/** Agrégat Antimicrobien (VM-01) : DDD datées sans effacement (EF-19), surveillance datée (EF-24), description (EF-02). */
class AntimicrobienTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final VoieAdministration IV = new VoieAdministration("IV");
    private static final LocalDate DEBUT = LocalDate.parse("2026-02-01");

    @Test
    void doitNaitreSansDddNiSurveillance() {
        // Act
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "VANCO");

        // Assert
        assertThat(antimicrobien.ddd()).isEmpty();
        assertThat(antimicrobien.surveillances()).isEmpty();
        assertThat(antimicrobien.estSousSurveillanceLe(DEBUT)).isFalse();
        assertThat(antimicrobien.locataire()).isEqualTo(LOCATAIRE);
        assertThat(antimicrobien.identite().code().valeur()).isEqualTo("VANCO");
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
    void doitGarderLAncienneDddQuandUneRevisionEstDefinie() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "PIP-TAZO");
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "14", AntimicrobienFabrique.REVISION_2019));

        // Act
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "12.5", AntimicrobienFabrique.REVISION_2026));

        // Assert
        assertThat(antimicrobien.ddd()).hasSize(2);
        assertThat(antimicrobien.dddEnVigueurLe(IV, LocalDate.parse("2025-12-31"))).get()
                .extracting(reference -> reference.quantite().valeur().toPlainString()).isEqualTo("14");
        assertThat(antimicrobien.dddEnVigueurLe(IV, AntimicrobienFabrique.REVISION_2026)).get()
                .extracting(reference -> reference.quantite().valeur().toPlainString()).isEqualTo("12.5");
    }

    @Test
    void doitRefuserDeuxDddDeLaMemeVoieALaMemeDate() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "PIP-TAZO");
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "14", AntimicrobienFabrique.REVISION_2019));
        DddReference doublon = AntimicrobienFabrique.ddd("IV", "16", AntimicrobienFabrique.REVISION_2019);

        // Act & Assert
        assertThatExceptionOfType(DddDejaDefinie.class).isThrownBy(() -> antimicrobien.definirDdd(doublon));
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
    void doitRendreUneDddEnVigueurParVoieTrieeParVoie() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.historise(LOCATAIRE, "PIP-TAZO");
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("AAA", "1", LocalDate.parse("2030-01-01")));

        // Act
        List<DddReference> enVigueur = antimicrobien.dddEnVigueurLe(LocalDate.parse("2026-06-30"));

        // Assert
        assertThat(enVigueur).containsExactly(AntimicrobienFabrique.ddd("IV", "12.5", AntimicrobienFabrique.REVISION_2026),
                AntimicrobienFabrique.ddd("PO", "2", AntimicrobienFabrique.REVISION_2019));
    }

    @Test
    void doitPlacerSousSurveillanceAPartirDeLaDate() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act
        antimicrobien.placerSousSurveillance(DEBUT);

        // Assert
        assertThat(antimicrobien.surveillances()).containsExactly(PeriodeSurveillance.ouverteLe(DEBUT));
        assertThat(antimicrobien.estSousSurveillanceLe(DEBUT.minusDays(1))).isFalse();
        assertThat(antimicrobien.estSousSurveillanceLe(DEBUT)).isTrue();
    }

    @Test
    void doitCesserDEtreSurveilleeALaDateDeRetraitSansEffacerLaPeriode() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(DEBUT);

        // Act
        antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2026-05-01"));

        // Assert
        assertThat(antimicrobien.surveillances()).containsExactly(new PeriodeSurveillance(DEBUT,
                Optional.of(LocalDate.parse("2026-05-01"))));
        assertThat(antimicrobien.estSousSurveillanceLe(LocalDate.parse("2026-04-30"))).isTrue();
        assertThat(antimicrobien.estSousSurveillanceLe(LocalDate.parse("2026-05-01"))).isFalse();
    }

    @Test
    void doitRouvrirUneSurveillanceApresUnRetraitEtGarderLesDeuxPeriodes() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(DEBUT);
        antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2026-05-01"));

        // Act
        antimicrobien.placerSousSurveillance(LocalDate.parse("2026-05-01"));

        // Assert
        assertThat(antimicrobien.surveillances()).hasSize(2);
        assertThat(antimicrobien.estSousSurveillanceLe(LocalDate.parse("2026-05-01"))).isTrue();
    }

    @Test
    void doitRefuserUneSecondeSurveillanceEnCours() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(DEBUT);

        // Act & Assert
        assertThatExceptionOfType(DejaSousSurveillance.class)
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(DEBUT.plusDays(10)));
    }

    @Test
    void doitRefuserUneSurveillanceQuiChevaucheraitLaPeriodeClose() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(DEBUT);
        antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2026-05-01"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(LocalDate.parse("2026-04-30")))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("effetDu",
                        Antimicrobien.DATE_SURVEILLANCE_INVALIDE)));
    }

    @Test
    void doitRefuserUnRetraitSansSurveillance() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act & Assert
        assertThatExceptionOfType(HorsSurveillance.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(DEBUT));
    }

    @Test
    void doitRefuserUnSecondRetrait() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(DEBUT);
        antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2026-05-01"));

        // Act & Assert
        assertThatExceptionOfType(HorsSurveillance.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2026-06-01")));
    }

    @Test
    void doitRefuserUnRetraitAnterieurAuDebut() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(DEBUT);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(DEBUT.minusDays(1)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("effetDu",
                        Antimicrobien.DATE_SURVEILLANCE_INVALIDE)));
    }

    @ParameterizedTest
    @NullSource
    void doitExigerLaDateDeMiseSousSurveillance(LocalDate date) {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> antimicrobien.placerSousSurveillance(date))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("effetDu",
                        Antimicrobien.DATE_REQUISE)));
    }

    @ParameterizedTest
    @NullSource
    void doitExigerLaDateDeRetrait(LocalDate date) {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(DEBUT);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(date))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("effetDu",
                        Antimicrobien.DATE_REQUISE)));
    }

    @Test
    void doitReconstituerLesPeriodesDansLOrdreChronologique() {
        // Arrange
        PeriodeSurveillance recente = PeriodeSurveillance.ouverteLe(LocalDate.parse("2026-03-01"));
        PeriodeSurveillance ancienne = new PeriodeSurveillance(LocalDate.parse("2024-01-01"),
                Optional.of(LocalDate.parse("2025-01-01")));
        Antimicrobien source = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "VANCO");

        // Act
        Antimicrobien reconstitue = new Antimicrobien(source.identite(), source.description(), List.of(),
                List.of(recente, ancienne));

        // Assert
        assertThat(reconstitue.surveillances()).containsExactly(ancienne, recente);
    }
}
