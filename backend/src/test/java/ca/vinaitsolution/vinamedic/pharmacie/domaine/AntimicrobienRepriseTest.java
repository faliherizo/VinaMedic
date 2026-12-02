package ca.vinaitsolution.vinamedic.pharmacie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.RepriseImpossible;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CirconstancesReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.MotifReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.NatureReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Reprise du référentiel (VM-01-R, ADR 0057) : annuler une DDD future, corriger une DDD en vigueur, annuler un retrait programmé —
 * et rien d'autre ; chaque reprise rend son entrée de journal (avant, après, motif, auteur, instant) et fait succéder la révision.
 * L'historique d'essai est daté de 2089 (DDD IV 14 et PO 2), 2096 (DDD IV 12,5), surveillance close en 2094-2095, en cours depuis
 * le 2096-03-01 ; « aujourd'hui » est choisi par chaque essai.
 */
class AntimicrobienRepriseTest {

    private static final LocalDate AVANT_TOUT = LocalDate.parse("2026-12-02");
    private static final LocalDate EN_2090 = LocalDate.parse("2090-06-01");
    private static final MotifReprise MOTIF = new MotifReprise("Saisie erronée : 12,5 au lieu de 1,25");
    private static final Reprise.Echeance IV_2096 = new Reprise.Echeance(Optional.of(new VoieAdministration("IV")),
            AntimicrobienFabrique.DDD_REVISEE);
    private static final Reprise.Echeance IV_2089 = new Reprise.Echeance(Optional.of(new VoieAdministration("IV")),
            AntimicrobienFabrique.DDD_INITIALE);

    private static Antimicrobien historise() {
        return AntimicrobienFabrique.historise(new LocataireId(UUID.randomUUID()), "PIP-TAZO");
    }

    private static CirconstancesReprise le(Antimicrobien antimicrobien, LocalDate aujourdhui) {
        return new CirconstancesReprise(MOTIF, aujourdhui, AntimicrobienFabrique.modification(antimicrobien));
    }

    @Test
    void doitRetirerLaDddFutureAnnulee() {
        // Arrange
        Antimicrobien antimicrobien = historise();

        // Act
        antimicrobien.annulerDdd(IV_2096, le(antimicrobien, AVANT_TOUT));

        // Assert
        assertThat(antimicrobien.historique().ddd()).containsExactly(AntimicrobienFabrique.ddd("IV", "14",
                AntimicrobienFabrique.DDD_INITIALE), AntimicrobienFabrique.ddd("PO", "2", AntimicrobienFabrique.DDD_INITIALE));
    }

    @Test
    void doitRendreLEntreeDuJournalDUneAnnulation() {
        // Arrange
        Antimicrobien antimicrobien = historise();

        // Act
        Reprise reprise = antimicrobien.annulerDdd(IV_2096, le(antimicrobien, AVANT_TOUT));

        // Assert
        assertThat(reprise).isEqualTo(new Reprise(NatureReprise.ANNULATION_DDD, IV_2096, new Reprise.Changement(
                Optional.of(AntimicrobienFabrique.ddd("IV", "12.5", AntimicrobienFabrique.DDD_REVISEE)), Optional.empty(),
                Optional.empty()), new Reprise.Trace(MOTIF, AntimicrobienFabrique.AUTRE_AUTEUR, AntimicrobienFabrique.MODIFIE_LE)));
    }

    @Test
    void doitFaireSuccederLaRevisionALAnnulation() {
        // Arrange
        Antimicrobien antimicrobien = historise();

        // Act
        antimicrobien.annulerDdd(IV_2096, le(antimicrobien, AVANT_TOUT));

        // Assert
        assertThat(antimicrobien.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(antimicrobien.revision().auteur()).contains(AntimicrobienFabrique.AUTRE_AUTEUR);
    }

    @Test
    void doitRefuserDAnnulerUneDddDejaEnVigueur() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        CirconstancesReprise en2090 = le(antimicrobien, EN_2090);

        // Act & Assert
        assertThatThrownBy(() -> antimicrobien.annulerDdd(IV_2089, en2090)).isInstanceOf(RepriseImpossible.class)
                .hasMessage(RepriseImpossible.DEJA_EN_VIGUEUR);
    }

    @Test
    void doitRefuserDAnnulerUneDddEntreeEnVigueurAujourdhui() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        CirconstancesReprise jourMeme = le(antimicrobien, AntimicrobienFabrique.DDD_INITIALE);

        // Act & Assert
        assertThatThrownBy(() -> antimicrobien.annulerDdd(IV_2089, jourMeme)).isInstanceOf(RepriseImpossible.class)
                .hasMessage(RepriseImpossible.DEJA_EN_VIGUEUR);
    }

    @Test
    void doitTenirPourIntrouvableUneDddDUneAutreDate() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        Reprise.Echeance inconnue = new Reprise.Echeance(Optional.of(new VoieAdministration("IV")), LocalDate.parse("2097-01-01"));
        CirconstancesReprise circonstances = le(antimicrobien, AVANT_TOUT);

        // Act & Assert
        assertThatExceptionOfType(DddIntrouvable.class).isThrownBy(() -> antimicrobien.annulerDdd(inconnue, circonstances));
    }

    @Test
    void doitTenirPourIntrouvableUneDddDUneAutreVoie() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        Reprise.Echeance inconnue = new Reprise.Echeance(Optional.of(new VoieAdministration("SC")), AntimicrobienFabrique.DDD_REVISEE);
        CirconstancesReprise circonstances = le(antimicrobien, AVANT_TOUT);

        // Act & Assert
        assertThatExceptionOfType(DddIntrouvable.class).isThrownBy(() -> antimicrobien.annulerDdd(inconnue, circonstances));
    }

    @Test
    void doitTenirPourIntrouvableUneEcheanceSansVoie() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        Reprise.Echeance sansVoie = new Reprise.Echeance(Optional.empty(), AntimicrobienFabrique.DDD_REVISEE);
        CirconstancesReprise circonstances = le(antimicrobien, AVANT_TOUT);

        // Act & Assert
        assertThatExceptionOfType(DddIntrouvable.class).isThrownBy(() -> antimicrobien.annulerDdd(sansVoie, circonstances));
    }

    @Test
    void doitRefuserUneAnnulationSurUneVersionDepassee() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        CirconstancesReprise depassee = new CirconstancesReprise(MOTIF, AVANT_TOUT, new Modification(new VersionAgregat(4),
                AntimicrobienFabrique.AUTRE_AUTEUR, AntimicrobienFabrique.MODIFIE_LE));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> antimicrobien.annulerDdd(IV_2096, depassee));
    }

    @Test
    void doitCorrigerUneDddEnVigueurALaMemeEcheance() {
        // Arrange
        Antimicrobien antimicrobien = historise();

        // Act
        Reprise reprise = antimicrobien.corrigerDdd(AntimicrobienFabrique.ddd("IV", "1.4", AntimicrobienFabrique.DDD_INITIALE),
                le(antimicrobien, EN_2090));

        // Assert
        assertThat(antimicrobien.dddEnVigueurLe(new VoieAdministration("IV"), EN_2090))
                .contains(AntimicrobienFabrique.ddd("IV", "1.4", AntimicrobienFabrique.DDD_INITIALE));
        assertThat(reprise.changement()).isEqualTo(new Reprise.Changement(
                Optional.of(AntimicrobienFabrique.ddd("IV", "14", AntimicrobienFabrique.DDD_INITIALE)),
                Optional.of(AntimicrobienFabrique.ddd("IV", "1.4", AntimicrobienFabrique.DDD_INITIALE)), Optional.empty()));
        assertThat(reprise.nature()).isEqualTo(NatureReprise.CORRECTION_DDD);
        assertThat(reprise.echeance()).isEqualTo(IV_2089);
    }

    @Test
    void doitGarderLaPlaceDeLaDddCorrigeeDansLHistorique() {
        // Arrange
        Antimicrobien antimicrobien = historise();

        // Act
        antimicrobien.corrigerDdd(AntimicrobienFabrique.ddd("IV", "1.4", AntimicrobienFabrique.DDD_INITIALE),
                le(antimicrobien, EN_2090));

        // Assert
        assertThat(antimicrobien.historique().ddd()).first().isEqualTo(AntimicrobienFabrique.ddd("IV", "1.4",
                AntimicrobienFabrique.DDD_INITIALE));
        assertThat(antimicrobien.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRefuserDeCorrigerUneDddQuiNAPasEncorePrisEffet() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        CirconstancesReprise en2090 = le(antimicrobien, EN_2090);

        // Act & Assert
        assertThatThrownBy(() -> antimicrobien.corrigerDdd(AntimicrobienFabrique.ddd("IV", "1", AntimicrobienFabrique.DDD_REVISEE),
                en2090)).isInstanceOf(RepriseImpossible.class).hasMessage(RepriseImpossible.PAS_ENCORE_EN_VIGUEUR);
    }

    @Test
    void doitTenirPourIntrouvableLaCorrectionDUneDddAbsente() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        CirconstancesReprise en2090 = le(antimicrobien, EN_2090);

        // Act & Assert
        assertThatExceptionOfType(DddIntrouvable.class).isThrownBy(() -> antimicrobien.corrigerDdd(AntimicrobienFabrique.ddd("SC",
                "1", AntimicrobienFabrique.DDD_INITIALE), en2090));
    }

    @Test
    void doitRouvrirLaPeriodeDontLeRetraitEstProgramme() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2097-01-01"), AVANT_TOUT,
                AntimicrobienFabrique.modification(antimicrobien));

        // Act
        Reprise reprise = antimicrobien.annulerRetrait(le(antimicrobien, AVANT_TOUT));

        // Assert
        assertThat(antimicrobien.historique().surveillances()).last()
                .isEqualTo(PeriodeSurveillance.ouverteLe(AntimicrobienFabrique.SURVEILLANCE_EN_COURS));
        assertThat(reprise).isEqualTo(new Reprise(NatureReprise.ANNULATION_RETRAIT, new Reprise.Echeance(Optional.empty(),
                AntimicrobienFabrique.SURVEILLANCE_EN_COURS), new Reprise.Changement(Optional.empty(), Optional.empty(),
                Optional.of(LocalDate.parse("2097-01-01"))), new Reprise.Trace(MOTIF, AntimicrobienFabrique.AUTRE_AUTEUR,
                AntimicrobienFabrique.MODIFIE_LE)));
        assertThat(antimicrobien.revision().version()).isEqualTo(new VersionAgregat(2));
    }

    @Test
    void doitRefuserDAnnulerUnRetraitDejaEffectif() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2097-01-01"), AVANT_TOUT,
                AntimicrobienFabrique.modification(antimicrobien));
        CirconstancesReprise lendemainDuRetrait = le(antimicrobien, LocalDate.parse("2097-01-01"));

        // Act & Assert
        assertThatThrownBy(() -> antimicrobien.annulerRetrait(lendemainDuRetrait)).isInstanceOf(RepriseImpossible.class)
                .hasMessage(RepriseImpossible.AUCUN_RETRAIT_PROGRAMME);
    }

    @Test
    void doitRefuserDAnnulerUnRetraitQuandLaPeriodeEstEnCours() {
        // Arrange
        Antimicrobien antimicrobien = historise();
        CirconstancesReprise circonstances = le(antimicrobien, AVANT_TOUT);

        // Act & Assert
        assertThatThrownBy(() -> antimicrobien.annulerRetrait(circonstances)).isInstanceOf(RepriseImpossible.class)
                .hasMessage(RepriseImpossible.AUCUN_RETRAIT_PROGRAMME);
    }

    @Test
    void doitRefuserDAnnulerUnRetraitSansAucunePeriode() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(new LocataireId(UUID.randomUUID()), "AMIKA");
        CirconstancesReprise circonstances = le(antimicrobien, AVANT_TOUT);

        // Act & Assert
        assertThatThrownBy(() -> antimicrobien.annulerRetrait(circonstances)).isInstanceOf(RepriseImpossible.class)
                .hasMessage(RepriseImpossible.AUCUN_RETRAIT_PROGRAMME);
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"neuf car.", "", "   ", "Motif avec\u0007une cloche"})
    void doitRefuserUnMotifInvalideSurSonChamp(String motif) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifReprise(motif))
                .satisfies(refus -> assertThat(refus.erreurs()).singleElement().satisfies(erreur -> {
                    assertThat(erreur.champ()).isEqualTo(MotifReprise.CHAMP);
                    assertThat(erreur.code()).isEqualTo(MotifReprise.INVALIDE);
                }));
    }

    @Test
    void doitRefuserUnMotifDePlusDeCinqCentsCaracteres() {
        // Arrange
        String long501 = "x".repeat(MotifReprise.MAXIMUM + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifReprise(long501));
    }

    @Test
    void doitExigerLeMotif() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new MotifReprise(null))
                .satisfies(refus -> assertThat(refus.erreurs()).singleElement()
                        .satisfies(erreur -> assertThat(erreur.code()).isEqualTo(MotifReprise.REQUIS)));
    }

    @Test
    void doitRetirerLesEspacesDuMotif() {
        // Act
        MotifReprise motif = new MotifReprise("  Saisie erronée de 14 g  ");

        // Assert
        assertThat(motif.valeur()).isEqualTo("Saisie erronée de 14 g");
    }

    @Test
    void doitAdmettreUnMotifDeCinqCentsCaracteres() {
        // Act
        MotifReprise motif = new MotifReprise("x".repeat(MotifReprise.MAXIMUM));

        // Assert
        assertThat(motif.valeur()).hasSize(MotifReprise.MAXIMUM);
    }
}
