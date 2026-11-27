package ca.vinaitsolution.vinamedic.pharmacie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Abreviation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAtc;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DateEffet;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Objets valeur du référentiel des antimicrobiens (VM-01) : chaque refus nomme son champ et son code stable. */
class PharmacieValeursTest {

    private static final LocalDate JOUR = LocalDate.parse("2026-01-01");

    static Stream<Arguments> refus() {
        Map<String, String> sansFrancais = Map.of("en-CA", "Vancomycin");
        Map<String, String> francaisBlanc = Map.of("fr-CA", "  ");
        Map<String, String> anglaisVide = Map.of("fr-CA", "Vancomycine", "en-CA", "");
        Map<String, String> anglaisNul = new HashMap<>(Map.of("fr-CA", "Vancomycine"));
        anglaisNul.put("en-CA", null);
        Map<String, String> tropLong = Map.of("fr-CA", "x".repeat(121));
        Map<String, String> espagnol = Map.of("fr-CA", "Vancomycine", "es-ES", "Vancomicina");
        return Stream.of(
                Arguments.of("code nul", (Executable) () -> new CodeAntimicrobien(null), "code", "pharmacie.antimicrobien.code-invalide"),
                Arguments.of("code minuscule", (Executable) () -> new CodeAntimicrobien("vanco"), "code", "pharmacie.antimicrobien.code-invalide"),
                Arguments.of("code trop long", (Executable) () -> new CodeAntimicrobien("A".repeat(41)), "code", "pharmacie.antimicrobien.code-invalide"),
                Arguments.of("libellés nuls", (Executable) () -> new Libelles(null), "libelles", "pharmacie.libelles.francais-requis"),
                Arguments.of("sans français", (Executable) () -> new Libelles(sansFrancais), "libelles", "pharmacie.libelles.francais-requis"),
                Arguments.of("français blanc", (Executable) () -> new Libelles(francaisBlanc), "libelles", "pharmacie.libelles.francais-requis"),
                Arguments.of("langue non prise en charge", (Executable) () -> new Libelles(espagnol), "libelles",
                        "pharmacie.libelles.langue-non-prise-en-charge"),
                Arguments.of("anglais vide", (Executable) () -> new Libelles(anglaisVide), "libelles", "pharmacie.libelles.invalide"),
                Arguments.of("anglais nul", (Executable) () -> new Libelles(anglaisNul), "libelles", "pharmacie.libelles.invalide"),
                Arguments.of("libellé trop long", (Executable) () -> new Libelles(tropLong), "libelles", "pharmacie.libelles.invalide"),
                Arguments.of("abréviation nulle", (Executable) () -> new Abreviation(null), "abreviation", "pharmacie.antimicrobien.abreviation-invalide"),
                Arguments.of("abréviation blanche", (Executable) () -> new Abreviation(" VAN"), "abreviation", "pharmacie.antimicrobien.abreviation-invalide"),
                Arguments.of("abréviation multiligne", (Executable) () -> new Abreviation("VA\nN"), "abreviation", "pharmacie.antimicrobien.abreviation-invalide"),
                Arguments.of("abréviation trop longue", (Executable) () -> new Abreviation("A".repeat(21)), "abreviation", "pharmacie.antimicrobien.abreviation-invalide"),
                Arguments.of("ATC nul", (Executable) () -> new CodeAtc(null), "codeAtc", "pharmacie.antimicrobien.atc-invalide"),
                Arguments.of("ATC de niveau 4", (Executable) () -> new CodeAtc("J01CR"), "codeAtc", "pharmacie.antimicrobien.atc-invalide"),
                Arguments.of("voie nulle", (Executable) () -> new VoieAdministration(null), "voie", "pharmacie.ddd.voie-invalide"),
                Arguments.of("voie minuscule", (Executable) () -> new VoieAdministration("iv"), "voie", "pharmacie.ddd.voie-invalide"),
                Arguments.of("quantité nulle", (Executable) () -> new QuantiteDdd(null), "quantite", "pharmacie.ddd.quantite-invalide"),
                Arguments.of("quantité zéro", (Executable) () -> new QuantiteDdd(BigDecimal.ZERO), "quantite", "pharmacie.ddd.quantite-invalide"),
                Arguments.of("quantité négative", (Executable) () -> new QuantiteDdd(new BigDecimal("-1")), "quantite", "pharmacie.ddd.quantite-invalide"),
                Arguments.of("quantité démesurée", (Executable) () -> new QuantiteDdd(new BigDecimal("1000000.0001")), "quantite", "pharmacie.ddd.quantite-invalide"),
                Arguments.of("cinq décimales", (Executable) () -> new QuantiteDdd(new BigDecimal("0.00001")), "quantite", "pharmacie.ddd.quantite-invalide"),
                Arguments.of("unité nulle", (Executable) () -> new UniteDose(null), "unite", "pharmacie.ddd.unite-invalide"),
                Arguments.of("unité minuscule", (Executable) () -> new UniteDose("g"), "unite", "pharmacie.ddd.unite-invalide"),
                Arguments.of("DDD sans date", (Executable) () -> AntimicrobienFabrique.ddd("IV", "1", null), "effetDu", "commun.validation.requis"),
                Arguments.of("date nulle", (Executable) () -> new DateEffet(null), "effetDu", "commun.validation.requis"),
                Arguments.of("date passée", (Executable) () -> DateEffet.auPlusTotLe(JOUR.minusDays(1), JOUR), "effetDu",
                        "pharmacie.date-effet.passee"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("refus")
    void doitRefuserUneSaisieInvalideEnNommantLeChamp(String cas, Executable construction, String champ, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(construction::execute)
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp(champ, code)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PIP-TAZO", "PIP.TAZO_2", "A"})
    void doitReconnaitreUnCodeLocalValide(String saisie) {
        // Act
        boolean valide = CodeAntimicrobien.estValide(saisie);

        // Assert
        assertThat(valide).isTrue();
        assertThat(new CodeAntimicrobien(saisie).valeur()).isEqualTo(saisie);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"pip", ""})
    void doitReconnaitreUnCodeLocalInvalideSansLeverDErreur(String saisie) {
        // Act
        boolean valide = CodeAntimicrobien.estValide(saisie);

        // Assert
        assertThat(valide).isFalse();
    }

    @Test
    void doitGarderUneCopieImmuableDesLibelles() {
        // Arrange
        Map<String, String> saisis = new HashMap<>(Map.of("fr-CA", "Vancomycine", "en-CA", "Vancomycin"));
        Libelles libelles = new Libelles(saisis);

        // Act
        saisis.put("fr-CA", "Autre");

        // Assert
        assertThat(libelles.parLangue()).containsEntry("fr-CA", "Vancomycine").hasSize(2);
    }

    @Test
    void doitReconstituerDesLibellesBilinguesDesColonnes() {
        // Act
        Libelles libelles = Libelles.de("Vancomycine", Optional.of("Vancomycin"));

        // Assert
        assertThat(libelles.francais()).isEqualTo("Vancomycine");
        assertThat(libelles.anglais()).contains("Vancomycin");
    }

    @Test
    void doitReconstituerDesLibellesSansAnglais() {
        // Act
        Libelles libelles = Libelles.de("Vancomycine", Optional.empty());

        // Assert
        assertThat(libelles.parLangue()).containsOnlyKeys("fr-CA");
        assertThat(libelles.anglais()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"V", "VANCO", "Pip/Tazo 4:1", "ABCDEFGHIJKLMNOPQRST"})
    void doitAccepterUneAbreviationLocale(String saisie) {
        // Act
        Abreviation abreviation = new Abreviation(saisie);

        // Assert
        assertThat(abreviation.valeur()).isEqualTo(saisie);
    }

    @Test
    void doitDeduireLaClasseAtcDuCodeDeNiveauCinq() {
        // Act
        CodeAtc code = new CodeAtc("J01CR05");

        // Assert
        assertThat(code.classe()).isEqualTo("J01CR");
        assertThat(code.valeur()).isEqualTo("J01CR05");
    }

    @Test
    void doitReconnaitreUneVoieSansLaConstruire() {
        // Act
        VoieAdministration voie = new VoieAdministration("IV");

        // Assert
        assertThat(voie.code()).isEqualTo("IV");
        assertThat(VoieAdministration.estValide("SC-1")).isTrue();
        assertThat(VoieAdministration.estValide(null)).isFalse();
        assertThat(VoieAdministration.estValide("")).isFalse();
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"14,14", "14.0000,14", "12.50,12.5", "100,100", "1000000,1000000", "0.0001,0.0001"})
    void doitNormaliserLaQuantiteSansNotationScientifique(BigDecimal saisie, String attendue) {
        // Act
        QuantiteDdd quantite = new QuantiteDdd(saisie);

        // Assert
        assertThat(quantite.valeur().toString()).isEqualTo(attendue);
    }

    @ParameterizedTest
    @ValueSource(strings = {"G", "MG", "MU", "UI", "MMOL"})
    void doitAccepterUnCodeDUnite(String saisie) {
        // Act
        UniteDose unite = new UniteDose(saisie);

        // Assert
        assertThat(unite.code()).isEqualTo(saisie);
    }

    @ParameterizedTest(name = "le {0} par rapport au 2026-01-01")
    @ValueSource(strings = {"2026-01-01", "2026-01-02"})
    void doitAccepterUneDateDEffetDuJourOuFuture(LocalDate date) {
        // Act
        DateEffet effet = DateEffet.auPlusTotLe(date, JOUR);

        // Assert
        assertThat(effet.valeur()).isEqualTo(date);
    }

    @ParameterizedTest(name = "DDD datée du 2026-01-01 applicable le {0} : {1}")
    @CsvSource({"2025-12-31,false", "2026-01-01,true", "2027-01-01,true"})
    void doitEntrerEnVigueurASaDateDEffet(LocalDate jour, boolean applicable) {
        // Arrange
        DddReference ddd = AntimicrobienFabrique.ddd("IV", "14", JOUR);

        // Act
        boolean resultat = ddd.estApplicableLe(jour);

        // Assert
        assertThat(resultat).isEqualTo(applicable);
    }

    @ParameterizedTest(name = "{0} {1} : même échéance = {2}")
    @CsvSource({"IV,2026-01-01,true", "IV,2026-01-02,false", "PO,2026-01-01,false"})
    void doitComparerLEcheanceParVoieEtDate(String voie, LocalDate effetDu, boolean attendu) {
        // Arrange
        DddReference ddd = AntimicrobienFabrique.ddd("IV", "14", JOUR);

        // Act
        boolean meme = ddd.memeEcheanceQue(AntimicrobienFabrique.ddd(voie, "2", effetDu));

        // Assert
        assertThat(meme).isEqualTo(attendu);
    }

    @ParameterizedTest(name = "période du 2026-01-01 au {0} : contient le {1} = {2}")
    @CsvSource({",2025-12-31,false", ",2026-01-01,true", ",2040-01-01,true", "2026-02-01,2026-01-31,true",
            "2026-02-01,2026-02-01,false"})
    void doitContenirLesJoursDuDebutInclusALaFinExclue(LocalDate fin, LocalDate jour, boolean attendu) {
        // Arrange
        PeriodeSurveillance periode = new PeriodeSurveillance(JOUR, Optional.ofNullable(fin));

        // Act
        boolean contient = periode.contient(jour);

        // Assert
        assertThat(contient).isEqualTo(attendu);
    }

    @Test
    void doitCloreUnePeriodeEnCours() {
        // Arrange
        PeriodeSurveillance ouverte = PeriodeSurveillance.ouverteLe(JOUR);

        // Act
        PeriodeSurveillance close = ouverte.closeLe(LocalDate.parse("2026-06-01"));

        // Assert
        assertThat(ouverte.estEnCours()).isTrue();
        assertThat(close.estEnCours()).isFalse();
        assertThat(close).isEqualTo(new PeriodeSurveillance(JOUR, Optional.of(LocalDate.parse("2026-06-01"))));
    }

    @Test
    void doitNaitreSansCatalogueDesigne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ParametresPharmacie parametres = ParametresPharmacie.initiaux(locataire);

        // Assert
        assertThat(parametres.locataire()).isEqualTo(locataire);
        assertThat(parametres.designation()).isEqualTo(new ParametresPharmacie.Designation(Optional.empty(), Optional.empty()));
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(parametres.revision().auteur()).isEmpty();
    }

    @Test
    void doitRemplacerLaDesignationDesCatalogues() {
        // Arrange
        ParametresPharmacie parametres = ParametresPharmacie.initiaux(new LocataireId(UUID.randomUUID()));
        ParametresPharmacie.Designation designation = new ParametresPharmacie.Designation(
                Optional.of(new CatalogueRef(UUID.randomUUID())), Optional.empty());

        // Act
        parametres.designer(designation, new Modification(VersionAgregat.INITIALE, AntimicrobienFabrique.AUTEUR,
                AntimicrobienFabrique.MODIFIE_LE));

        // Assert
        assertThat(parametres.designation()).isEqualTo(designation);
        assertThat(parametres.revision()).isEqualTo(new Revision(new VersionAgregat(1), Optional.of(AntimicrobienFabrique.AUTEUR),
                AntimicrobienFabrique.MODIFIE_LE));
    }

    @Test
    void doitRefuserUneDesignationSurUneVersionDepassee() {
        // Arrange
        ParametresPharmacie parametres = ParametresPharmacie.initiaux(new LocataireId(UUID.randomUUID()));
        Modification depassee = new Modification(new VersionAgregat(3), AntimicrobienFabrique.AUTEUR,
                AntimicrobienFabrique.MODIFIE_LE);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> parametres.designer(ParametresPharmacie.Designation.AUCUNE, depassee))
                .satisfies(refus -> assertThat(refus.sujetAuteur()).isEmpty());
    }
}
