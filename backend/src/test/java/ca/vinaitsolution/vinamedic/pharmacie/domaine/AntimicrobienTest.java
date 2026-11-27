package ca.vinaitsolution.vinamedic.pharmacie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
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

import java.time.Instant;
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
    private static final Revision REVISION_7 = new Revision(new VersionAgregat(7), Optional.empty(), Instant.EPOCH);

    private static Antimicrobien surveille() {
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        antimicrobien.placerSousSurveillance(AUJOURDHUI, AUJOURDHUI, modification(antimicrobien));
        return antimicrobien;
    }

    private static Antimicrobien retire() {
        Antimicrobien antimicrobien = surveille();
        antimicrobien.retirerDeLaSurveillance(RETRAIT, AUJOURDHUI, modification(antimicrobien));
        return antimicrobien;
    }

    private static Modification modification(Antimicrobien antimicrobien) {
        return AntimicrobienFabrique.modification(antimicrobien);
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
        assertThat(antimicrobien.revision()).isEqualTo(Revision.initiale(AntimicrobienFabrique.AUTEUR, AntimicrobienFabrique.CREE_LE));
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
        antimicrobien.decrire(nouvelle, modification(antimicrobien));

        // Assert
        assertThat(antimicrobien.description()).isEqualTo(nouvelle);
        assertThat(antimicrobien.identite().code().valeur()).isEqualTo("VANCO");
        assertThat(antimicrobien.revision()).isEqualTo(new Revision(new VersionAgregat(1),
                Optional.of(AntimicrobienFabrique.AUTRE_AUTEUR), AntimicrobienFabrique.MODIFIE_LE));
    }

    @Test
    void doitGarderLaDddEnVigueurAvantUneRevisionFuture() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "PIP-TAZO");
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "14", AUJOURDHUI), AUJOURDHUI, modification(antimicrobien));

        // Act
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "12.5", RETRAIT), AUJOURDHUI, modification(antimicrobien));

        // Assert
        assertThat(antimicrobien.historique().ddd()).hasSize(2);
        assertThat(antimicrobien.revision().version()).isEqualTo(new VersionAgregat(2));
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
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> antimicrobien.definirDdd(passee, AUJOURDHUI, modification(antimicrobien)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.PASSEE)));
    }

    @Test
    void doitRefuserDeuxDddDeLaMemeVoieALaMemeDate() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "PIP-TAZO");
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "14", AUJOURDHUI), AUJOURDHUI, modification(antimicrobien));
        DddReference doublon = AntimicrobienFabrique.ddd("IV", "16", AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(DddDejaDefinie.class).isThrownBy(() -> antimicrobien.definirDdd(doublon, AUJOURDHUI, modification(antimicrobien)));
    }

    @ParameterizedTest(name = "voie {0} le {1} : aucune DDD")
    @CsvSource({"IV,2088-12-31", "SC,2096-06-30"})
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
        PeriodeSurveillance ouverte = antimicrobien.placerSousSurveillance(AUJOURDHUI, AUJOURDHUI, modification(antimicrobien));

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
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(AUJOURDHUI.minusDays(1), AUJOURDHUI, modification(antimicrobien)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.PASSEE)));
    }

    @Test
    void doitCesserDEtreSurveilleeALaDateDeRetraitSansEffacerLaPeriode() {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act
        PeriodeSurveillance close = antimicrobien.retirerDeLaSurveillance(RETRAIT, AUJOURDHUI, modification(antimicrobien));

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
        antimicrobien.placerSousSurveillance(RETRAIT, AUJOURDHUI, modification(antimicrobien));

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
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(AUJOURDHUI.plusDays(10), AUJOURDHUI, modification(antimicrobien)));
    }

    @Test
    void doitRefuserUneSurveillanceQuiChevaucheraitLaPeriodeClose() {
        // Arrange
        Antimicrobien antimicrobien = retire();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(RETRAIT.minusDays(1), AUJOURDHUI, modification(antimicrobien)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        surLaDate(Antimicrobien.CHEVAUCHEMENT)));
    }

    @Test
    void doitRefuserUnRetraitSansSurveillance() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act & Assert
        assertThatExceptionOfType(HorsSurveillance.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(RETRAIT, AUJOURDHUI, modification(antimicrobien)));
    }

    @Test
    void doitRefuserUnSecondRetrait() {
        // Arrange
        Antimicrobien antimicrobien = retire();

        // Act & Assert
        assertThatExceptionOfType(HorsSurveillance.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(RETRAIT.plusDays(1), AUJOURDHUI, modification(antimicrobien)));
    }

    @ParameterizedTest(name = "retrait le {0}, période ouverte le 2026-02-01 : fin non postérieure au début")
    @CsvSource({"2026-02-01", "2026-01-31"})
    void doitExigerUnRetraitPosterieurAuDebutDeLaPeriode(LocalDate fin) {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(fin, fin, modification(antimicrobien)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        surLaDate(Antimicrobien.FIN_AVANT_DEBUT)));
    }

    @Test
    void doitRefuserUnRetraitAvantAujourdhui() {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(RETRAIT, RETRAIT.plusDays(1), modification(antimicrobien)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.PASSEE)));
    }

    @ParameterizedTest
    @NullSource
    void doitExigerLaDateDeMiseSousSurveillance(LocalDate date) {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> antimicrobien.placerSousSurveillance(date, AUJOURDHUI, modification(antimicrobien)))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(surLaDate(DateEffet.REQUISE)));
    }

    @ParameterizedTest
    @NullSource
    void doitExigerLaDateDeRetrait(LocalDate date) {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(date, AUJOURDHUI, modification(antimicrobien)))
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
                new Antimicrobien.Historique(List.of(), List.of(recente, ancienne)), REVISION_7);

        // Assert
        assertThat(reconstitue.historique().surveillances()).containsExactly(ancienne, recente);
        assertThat(reconstitue.revision()).isEqualTo(REVISION_7);
    }

    @Test
    void doitRefuserUneModificationPrepareeSurUneVersionDepasseeSansRienChanger() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "VANCO");
        Modification depassee = modification(antimicrobien);
        antimicrobien.decrire(AntimicrobienFabrique.description("VAN", "J01XA01"), modification(antimicrobien));
        Antimicrobien.Description avant = antimicrobien.description();

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> antimicrobien.decrire(AntimicrobienFabrique.description("V", "J01XA02"), depassee))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).contains(AntimicrobienFabrique.AUTRE_AUTEUR.sujet()))
                .satisfies(refus -> assertThat(antimicrobien.description()).isEqualTo(avant));
    }

    @Test
    void doitRefuserUnAjoutPrepareSurUneVersionDepasseeSansLeGarder() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        Modification depassee = modification(antimicrobien);
        antimicrobien.definirDdd(AntimicrobienFabrique.ddd("IV", "2", AUJOURDHUI), AUJOURDHUI, modification(antimicrobien));
        DddReference ajout = AntimicrobienFabrique.ddd("PO", "3", AUJOURDHUI);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> antimicrobien.definirDdd(ajout, AUJOURDHUI, depassee))
                .satisfies(refus -> assertThat(antimicrobien.historique().ddd()).hasSize(1));
    }

    @Test
    void doitRefuserUneSurveillancePrepareeSurUneVersionDepassee() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        Modification depassee = modification(antimicrobien);
        antimicrobien.decrire(antimicrobien.description(), modification(antimicrobien));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> antimicrobien.placerSousSurveillance(AUJOURDHUI, AUJOURDHUI, depassee))
                .satisfies(refus -> assertThat(antimicrobien.historique().surveillances()).isEmpty());
    }

    @Test
    void doitRefuserUnRetraitPrepareSurUneVersionDepassee() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        Modification depassee = modification(antimicrobien);
        antimicrobien.placerSousSurveillance(AUJOURDHUI, AUJOURDHUI, modification(antimicrobien));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> antimicrobien.retirerDeLaSurveillance(RETRAIT, AUJOURDHUI, depassee))
                .satisfies(refus -> assertThat(antimicrobien.estSousSurveillanceLe(RETRAIT)).isTrue());
    }

    @Test
    void doitAvancerLaVersionDeUnAChaqueEcritureAuNomDeSonAuteur() {
        // Arrange
        Antimicrobien antimicrobien = surveille();

        // Act
        antimicrobien.retirerDeLaSurveillance(RETRAIT, AUJOURDHUI, modification(antimicrobien));

        // Assert
        assertThat(antimicrobien.revision()).isEqualTo(new Revision(new VersionAgregat(2),
                Optional.of(AntimicrobienFabrique.AUTRE_AUTEUR), AntimicrobienFabrique.MODIFIE_LE));
    }

    @Test
    void doitNePasAvancerLaVersionDUneSaisieRefusee() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(LOCATAIRE, "MERO");
        DddReference passee = AntimicrobienFabrique.ddd("IV", "14", AUJOURDHUI.minusDays(1));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> antimicrobien.definirDdd(passee, AUJOURDHUI, modification(antimicrobien)))
                .satisfies(refus -> assertThat(antimicrobien.revision().version()).isEqualTo(VersionAgregat.INITIALE));
    }
}
