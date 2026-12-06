package ca.vinaitsolution.vinamedic.consommation.domaine;

import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Medecin;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionDejaDefinie;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.PatientIntrouvable;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AntibiotiquesInfection;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AxeRegroupement;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CleLigne;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeDimension;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DddDatee;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DemandeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FacteurConversion;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FenetreAntibiotiques;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FenetreInfection;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FiltresConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Jours;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.JoursPresenceLieu;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Molecule;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MoleculeFenetre;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MotifNonCalculable;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.PeriodeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Presence;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ResultatConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.SourcesCalcul;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Taux;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.A;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.B;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.H1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.H2;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.LIEU_A;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.P1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.S1;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.ddd;
import static ca.vinaitsolution.vinamedic.consommation.domaine.JeuReferenceDomaine.molecule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Objets valeur du module consommation (VM-07) : bornes, formes et règles de calcul qu'ils portent. */
class ConsommationValeursTest {

    private static final Molecule AMOX = molecule("AMOX", "J01CA04", ddd("PO 1 G 2020-01-01", "PO 1.5 G 2026-07-06",
            "IV 3 G 2021-01-01"));
    private static final LocalDate JOUR = LocalDate.parse("2026-07-03");

    @Test
    void doitLireLesAxesNommes() {
        // Act
        Set<AxeRegroupement> axes = AxeRegroupement.lire(List.of("UNITE", "MOLECULE", "UNITE"));

        // Assert
        assertThat(axes).containsExactly(AxeRegroupement.UNITE, AxeRegroupement.MOLECULE);
    }

    @Test
    void doitRefuserUnAxeInconnuSurLeChampRegrouperPar() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> AxeRegroupement.lire(List.of("UNITE", "unite")))
                .extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("regrouperPar", "consommation.regroupement.invalide")));
    }

    @Test
    void doitLireAucunAxe() {
        // Act
        Set<AxeRegroupement> axes = AxeRegroupement.lire(List.of());

        // Assert
        assertThat(axes).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("ventilations")
    void doitReconnaitreUneVentilationParLieuxSeulement(Set<AxeRegroupement> axes, boolean attendu) {
        // Act
        boolean lieux = AxeRegroupement.sontDesLieux(axes);

        // Assert
        assertThat(lieux).isEqualTo(attendu);
    }

    static Stream<Arguments> ventilations() {
        return Stream.of(Arguments.of(Set.of(), false), Arguments.of(Set.of(AxeRegroupement.UNITE), true),
                Arguments.of(Set.of(AxeRegroupement.INSTALLATION), true),
                Arguments.of(Set.of(AxeRegroupement.INSTALLATION, AxeRegroupement.UNITE), true),
                Arguments.of(Set.of(AxeRegroupement.UNITE, AxeRegroupement.MOLECULE), false),
                Arguments.of(Set.of(AxeRegroupement.VOIE), false));
    }

    /** Dose orale d'amoxicilline prescrite par la Dre Tremblay (VM-18). */
    private static final Dose DOSE_PO = new Dose(UUID.randomUUID(), Optional.empty(), new Dose.Produit("AMOX", "PO", BigDecimal.ONE, "G"),
            LocalDateTime.parse("2026-03-01T08:00"), Optional.of(new Medecin("1234567", Optional.of("Tremblay, Anne"))));

    @Test
    void doitConstruireLaCleDesSeulsAxesDemandes() {
        // Act
        CleLigne cle = CleLigne.de(EnumSet.of(AxeRegroupement.UNITE, AxeRegroupement.CLASSE_ATC), LIEU_A, AMOX, DOSE_PO);

        // Assert
        assertThat(cle).isEqualTo(new CleLigne(Optional.empty(), Optional.of(A), Optional.empty(), Optional.of("J01CA"),
                Optional.empty(), Optional.empty()));
    }

    @Test
    void doitConstruireLaCleDeTousLesAxes() {
        // Act
        CleLigne cle = CleLigne.de(EnumSet.allOf(AxeRegroupement.class), LIEU_A, AMOX, DOSE_PO);

        // Assert
        assertThat(cle).isEqualTo(new CleLigne(Optional.of(H1), Optional.of(A), Optional.of("AMOX"), Optional.of("J01CA"),
                Optional.of("PO"), Optional.of(new Medecin("1234567", Optional.empty()))));
        assertThat(cle.medecin().flatMap(Medecin::nom)).contains("Tremblay, Anne");
    }

    @Test
    void doitConstruireLaCleDUnLieuSeul() {
        // Act
        CleLigne cle = CleLigne.duLieu(EnumSet.of(AxeRegroupement.INSTALLATION), LIEU_A);

        // Assert
        assertThat(cle).isEqualTo(new CleLigne(Optional.of(H1), Optional.empty(), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty()));
    }

    @Test
    void doitOrdonnerLesClesAxeParAxe() {
        // Arrange
        List<CleLigne> cles = List.of(
                new CleLigne(Optional.of(H2), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()),
                new CleLigne(Optional.of(H1), Optional.of(B), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()),
                new CleLigne(Optional.of(H1), Optional.of(A), Optional.of("VANCO"), Optional.empty(), Optional.empty(), Optional.empty()),
                new CleLigne(Optional.of(H1), Optional.of(A), Optional.of("AMOX"), Optional.of("J01CA"), Optional.of("PO"), Optional.empty()),
                new CleLigne(Optional.of(H1), Optional.of(A), Optional.of("AMOX"), Optional.of("J01CA"), Optional.of("IV"), Optional.empty()),
                new CleLigne(Optional.of(H1), Optional.of(A), Optional.of("AMOX"), Optional.empty(), Optional.empty(), Optional.empty()),
                new CleLigne(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()));

        // Act
        List<CleLigne> ordonnees = new TreeSet<>(cles).stream().toList();

        // Assert
        assertThat(ordonnees).containsExactly(cles.get(6), cles.get(5), cles.get(4), cles.get(3), cles.get(2), cles.get(1),
                cles.get(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"G", "MG", "PIP-TAZO", "A_1.2", "0123456789012345678901234567890123456789"})
    void doitAccepterUnCodeDeDimensionBienForme(String code) {
        // Act
        boolean valide = CodeDimension.estValide(code);

        // Assert
        assertThat(valide).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"mg", "-G", "G G", "01234567890123456789012345678901234567890"})
    void doitRefuserUnCodeDeDimensionMalForme(String code) {
        // Act
        boolean valide = CodeDimension.estValide(code);

        // Assert
        assertThat(valide).isFalse();
    }

    @Test
    void doitLireUneUniteBienFormee() {
        // Act
        CodeUnite unite = CodeUnite.lire("MCG", "uniteSource");

        // Assert
        assertThat(unite.valeur()).isEqualTo("MCG");
    }

    @Test
    void doitRefuserUneUniteMalFormeeSurLeChampNomme() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CodeUnite.lire("mg", "uniteCible"))
                .extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("uniteCible", "consommation.conversion.unite-invalide")));
    }

    @Test
    void doitRefuserDeConstruireUneUniteMalFormee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CodeUnite(null)).withMessage("unite");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void doitRefuserUneDddSansQuantitePositive(String quantite) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new DddDatee("IV", new BigDecimal(quantite), "G", JOUR))
                .withMessage("quantite");
    }

    @Test
    void doitPorterLeJourLaMoleculeEtLaVoieDeLaDose() {
        // Arrange
        Dose dose = JeuReferenceDomaine.dose(P1, "2026-07-03T23:59", "AMOX 1 G PO");

        // Act
        LocalDate jour = dose.jour();

        // Assert
        assertThat(jour).isEqualTo(JOUR);
        assertThat(dose.molecule()).isEqualTo("AMOX");
        assertThat(dose.voie()).isEqualTo("PO");
    }

    @ParameterizedTest
    @CsvSource({"0.001, 0.001", "0.0010, 0.001", "1000, 1000", "1E+3, 1000", "999999999999.999999999999, 999999999999.999999999999",
        "0.000000000001, 0.000000000001", "2.50, 2.5"})
    void doitNormaliserUnFacteurAdmis(String facteur, String attendu) {
        // Act
        FacteurConversion conversion = new FacteurConversion(new BigDecimal(facteur));

        // Assert
        assertThat(conversion.valeur().toPlainString()).isEqualTo(attendu);
        assertThat(conversion.valeur().scale()).isNotNegative();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-0.5", "1000000000000", "1000000000000.000000000001", "1000000000001", "0.0000000000001"})
    void doitRefuserUnFacteurHorsBornes(String facteur) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FacteurConversion(new BigDecimal(facteur)))
                .extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("facteur", "consommation.conversion.facteur-invalide")));
    }

    @Test
    void doitRefuserUnFacteurAbsent() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FacteurConversion(null))
                .extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("facteur", "consommation.conversion.facteur-invalide")));
    }

    @Test
    void doitBornerLesFenetresAutourDeLEpisode() {
        // Arrange
        FenetreInfection fenetre = new FenetreInfection(LocalDate.parse("2026-07-06"), 5, 3);

        // Act
        Jours avant = fenetre.avant();

        // Assert
        assertThat(avant).isEqualTo(new Jours(LocalDate.parse("2026-07-01"), LocalDate.parse("2026-07-05")));
        assertThat(fenetre.pendant()).isEqualTo(new Jours(LocalDate.parse("2026-07-06"), LocalDate.parse("2026-07-08")));
    }

    @ParameterizedTest
    @CsvSource({"1, 1", "365, 365"})
    void doitAccepterDesFenetresDeUnATroisCentSoixanteCinqJours(int joursAvant, int joursPendant) {
        // Act
        FenetreInfection fenetre = new FenetreInfection(JOUR, joursAvant, joursPendant);

        // Assert
        assertThat(fenetre.avant().du()).isEqualTo(JOUR.minusDays(joursAvant));
        assertThat(fenetre.pendant().au()).isEqualTo(JOUR.plusDays(joursPendant - 1L));
    }

    @Test
    void doitRapporterToutesLesErreursDeLaFenetreEnUneFois() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FenetreInfection(null, 0, 366))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(
                        new ErreurChamp("episodeLe", "consommation.episode.requis"),
                        new ErreurChamp("joursAvant", "consommation.fenetre.jours-invalides"),
                        new ErreurChamp("joursPendant", "consommation.fenetre.jours-invalides")));
    }

    @Test
    void doitRefuserDesFenetresTropLonguesOuNulles() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FenetreInfection(JOUR, 366, 0))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(
                        new ErreurChamp("joursAvant", "consommation.fenetre.jours-invalides"),
                        new ErreurChamp("joursPendant", "consommation.fenetre.jours-invalides")));
    }

    @Test
    void doitAccepterCinquanteValeursParFiltre() {
        // Arrange
        Set<String> codes = codes(FiltresConsommation.VALEURS_MAXIMUM);

        // Act
        FiltresConsommation filtres = new FiltresConsommation(uuids(50), uuids(50), codes, Set.of("J01", "J", "J01D", "J01DD",
                "J01DD04"), codes, Set.of());

        // Assert
        assertThat(filtres.molecules()).hasSize(50);
        assertThat(filtres.installations()).hasSize(50);
    }

    @Test
    void doitRefuserPlusDeCinquanteValeursSurChaqueFiltre() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FiltresConsommation(uuids(51), uuids(51),
                        codes(51), Set.of(), codes(51), Set.of())).extracting(ValidationEchouee::erreurs).isEqualTo(List.of(
                        new ErreurChamp("installation", "consommation.filtre.trop-de-valeurs"),
                        new ErreurChamp("unite", "consommation.filtre.trop-de-valeurs"),
                        new ErreurChamp("molecule", "consommation.filtre.trop-de-valeurs"),
                        new ErreurChamp("voie", "consommation.filtre.trop-de-valeurs")));
    }

    @Test
    void doitRefuserDesValeursMalFormeesSurChaqueFiltre() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FiltresConsommation(Set.of(), Set.of(),
                        Set.of("amox"), Set.of("J1"), Set.of("i v"), Set.of("dr tremblay"))).extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("molecule", "consommation.filtre.molecule-invalide"),
                        new ErreurChamp("classeAtc", "consommation.filtre.classe-atc-invalide"),
                        new ErreurChamp("voie", "consommation.filtre.voie-invalide"),
                        new ErreurChamp("medecin", "consommation.filtre.medecin-invalide")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"j01", "J01DD045", "J0", "J01D4", "J01DDA", "01"})
    void doitRefuserUnPrefixeAtcMalForme(String prefixe) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> JeuReferenceDomaine.classes(prefixe))
                .extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("classeAtc", "consommation.filtre.classe-atc-invalide")));
    }

    @ParameterizedTest
    @MethodSource("moleculesRetenues")
    void doitRetenirLesMoleculesDeLaPopulation(FiltresConsommation filtres, Molecule molecule, boolean attendu) {
        // Act
        boolean retenue = filtres.retient(molecule);

        // Assert
        assertThat(retenue).isEqualTo(attendu);
    }

    static Stream<Arguments> moleculesRetenues() {
        Molecule sansAtc = new Molecule("INCONNU", Optional.empty(), Optional.empty(), List.of());
        return Stream.of(Arguments.of(FiltresConsommation.aucun(), AMOX, true),
                Arguments.of(JeuReferenceDomaine.molecules("AMOX"), AMOX, true),
                Arguments.of(JeuReferenceDomaine.molecules("VANCO"), AMOX, false),
                Arguments.of(JeuReferenceDomaine.classes("J01D", "J01C"), AMOX, true),
                Arguments.of(JeuReferenceDomaine.classes("J01D"), AMOX, false),
                Arguments.of(JeuReferenceDomaine.classes("J01"), sansAtc, false),
                Arguments.of(new FiltresConsommation(Set.of(), Set.of(), Set.of("AMOX"), Set.of("J01D"), Set.of(), Set.of()), AMOX, false),
                Arguments.of(new FiltresConsommation(Set.of(), Set.of(), Set.of("AMOX"), Set.of("J01CA04"), Set.of(), Set.of()), AMOX,
                        true));
    }

    @ParameterizedTest
    @MethodSource("lieuxRetenus")
    void doitRetenirLesLieuxDeLaPopulation(FiltresConsommation filtres, boolean attendu) {
        // Act
        boolean retenu = filtres.retient(LIEU_A);

        // Assert
        assertThat(retenu).isEqualTo(attendu);
    }

    static Stream<Arguments> lieuxRetenus() {
        return Stream.of(Arguments.of(FiltresConsommation.aucun(), true),
                Arguments.of(JeuReferenceDomaine.installations(H1), true),
                Arguments.of(JeuReferenceDomaine.installations(H2), false),
                Arguments.of(JeuReferenceDomaine.unites(A, B), true),
                Arguments.of(JeuReferenceDomaine.unites(B), false),
                Arguments.of(new FiltresConsommation(Set.of(H1), Set.of(B), Set.of(), Set.of(), Set.of(), Set.of()), false));
    }

    @ParameterizedTest
    @MethodSource("voiesRetenues")
    void doitRetenirLesVoiesDeLaPopulation(FiltresConsommation filtres, String voie, boolean attendu) {
        // Act
        boolean retenue = filtres.retientVoie(voie);

        // Assert
        assertThat(retenue).isEqualTo(attendu);
    }

    static Stream<Arguments> voiesRetenues() {
        return Stream.of(Arguments.of(FiltresConsommation.aucun(), "IV", true),
                Arguments.of(JeuReferenceDomaine.voies("PO"), "PO", true), Arguments.of(JeuReferenceDomaine.voies("PO"), "IV", false));
    }

    @ParameterizedTest
    @MethodSource("restrictions")
    void doitDireQuelsFiltresRestreignentLaPopulation(FiltresConsommation filtres, boolean lieux, boolean molecules) {
        // Act
        boolean restreintLesLieux = filtres.restreintLesLieux();

        // Assert
        assertThat(restreintLesLieux).isEqualTo(lieux);
        assertThat(filtres.restreintLesMolecules()).isEqualTo(molecules);
    }

    static Stream<Arguments> restrictions() {
        return Stream.of(Arguments.of(FiltresConsommation.aucun(), false, false),
                Arguments.of(JeuReferenceDomaine.installations(H1), true, false),
                Arguments.of(JeuReferenceDomaine.unites(A), true, false),
                Arguments.of(JeuReferenceDomaine.molecules("AMOX"), false, true),
                Arguments.of(JeuReferenceDomaine.classes("J01"), false, true),
                Arguments.of(JeuReferenceDomaine.voies("IV"), false, false));
    }

    @Test
    void doitRefuserDesJoursInverses() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Jours(JOUR, JOUR.minusDays(1))).withMessage("au");
    }

    @ParameterizedTest
    @CsvSource({"2026-07-01, true", "2026-07-03, true", "2026-07-05, true", "2026-06-30, false", "2026-07-06, false"})
    void doitContenirSesJoursInclus(LocalDate jour, boolean attendu) {
        // Arrange
        Jours jours = new Jours(LocalDate.parse("2026-07-01"), LocalDate.parse("2026-07-05"));

        // Act
        boolean contenu = jours.contient(jour);

        // Assert
        assertThat(contenu).isEqualTo(attendu);
    }

    @Test
    void doitRefuserDesJoursPresenceNegatifs() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new JoursPresenceLieu(LIEU_A, -1)).withMessage("jours");
    }

    @Test
    void doitAccepterAucunJourPresence() {
        // Act
        JoursPresenceLieu jours = new JoursPresenceLieu(LIEU_A, 0);

        // Assert
        assertThat(jours.jours()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"PO, 2026-07-05, 1", "PO, 2026-07-06, 1.5", "PO, 2026-12-31, 1.5", "IV, 2021-01-01, 3"})
    void doitRendreLaDddDeLaVoieEnVigueurAuJour(String voie, LocalDate jour, String attendue) {
        // Act
        Optional<DddDatee> ddd = AMOX.dddEnVigueur(voie, jour);

        // Assert
        assertThat(ddd).map(DddDatee::quantite).contains(new BigDecimal(attendue));
    }

    @ParameterizedTest
    @CsvSource({"PO, 2019-12-31", "IV, 2020-12-31", "IM, 2026-07-06"})
    void doitNeRendreAucuneDddAvantSaDateDEffetOuPourUneAutreVoie(String voie, LocalDate jour) {
        // Act
        Optional<DddDatee> ddd = AMOX.dddEnVigueur(voie, jour);

        // Assert
        assertThat(ddd).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"J, true", "J01CA, true", "J01CA04, true", "J01D, false"})
    void doitAppartenirAuxClassesPrefixantSonCodeAtc(String prefixe, boolean attendu) {
        // Act
        boolean appartient = AMOX.appartientA(prefixe);

        // Assert
        assertThat(appartient).isEqualTo(attendu);
    }

    @Test
    void doitNAppartenirANullClasseSansCodeAtc() {
        // Arrange
        Molecule sansAtc = new Molecule("INCONNU", Optional.empty(), Optional.empty(), List.of());

        // Act
        boolean appartient = sansAtc.appartientA("J");

        // Assert
        assertThat(appartient).isFalse();
    }

    @Test
    void doitAccepterUnePeriodeDeTroisCentSoixanteSixJours() {
        // Act
        PeriodeConsommation periode = new PeriodeConsommation(LocalDate.parse("2024-01-01"), LocalDate.parse("2024-12-31"));

        // Assert
        assertThat(periode.contient(LocalDate.parse("2024-12-31"))).isTrue();
        assertThat(periode.contient(LocalDate.parse("2024-01-01"))).isTrue();
        assertThat(periode.contient(LocalDate.parse("2025-01-01"))).isFalse();
        assertThat(periode.contient(LocalDate.parse("2023-12-31"))).isFalse();
    }

    @Test
    void doitAccepterUnePeriodeDUnJour() {
        // Act
        PeriodeConsommation periode = new PeriodeConsommation(JOUR, JOUR);

        // Assert
        assertThat(periode.du()).isEqualTo(periode.au());
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {"-, 2026-07-10, du, consommation.periode.requise",
        "2026-07-01, -, au, consommation.periode.requise", "2026-07-10, 2026-07-09, au, consommation.periode.inversee",
        "2024-01-01, 2025-01-01, au, consommation.periode.trop-longue"})
    void doitRefuserUnePeriodeInvalideSurLeChampNomme(LocalDate du, LocalDate au, String champ, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PeriodeConsommation(du, au))
                .extracting(ValidationEchouee::erreurs).isEqualTo(List.of(new ErreurChamp(champ, code)));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {"2026-07-04T08:00, -, true", "2026-07-04T07:59, -, false",
        "2026-07-04T08:00, 2026-07-04T08:01, true", "2026-07-04T08:01, 2026-07-04T08:01, false"})
    void doitCouvrirLesInstantsDuMouvementSuivantExclu(LocalDateTime instant, LocalDateTime fin, boolean attendu) {
        // Arrange
        Presence presence = new Presence(S1, P1, LIEU_A, LocalDateTime.parse("2026-07-04T08:00"), Optional.ofNullable(fin));

        // Act
        boolean couvert = presence.couvre(instant);

        // Assert
        assertThat(couvert).isEqualTo(attendu);
    }

    @Test
    void doitProtegerLesMoleculesSignalees() {
        // Arrange
        ResultatConsommation.NonCalculable signalement = new ResultatConsommation.NonCalculable(MotifNonCalculable.DDD_ABSENTE,
                1, new TreeSet<>(List.of("FOSFO")));
        signalement.molecules().add("AUTRE");

        // Act
        SortedSet<String> molecules = signalement.molecules();

        // Assert
        assertThat(molecules).containsExactly("FOSFO");
    }

    @Test
    void doitProtegerLesVoiesDUneMoleculeDeFenetre() {
        // Arrange
        MoleculeFenetre molecule = new MoleculeFenetre("AMOX", 1, 1, Optional.empty(), 1, new Jours(JOUR, JOUR),
                new TreeSet<>(List.of("PO")));
        molecule.voies().add("IV");

        // Act
        SortedSet<String> voies = molecule.voies();

        // Assert
        assertThat(voies).containsExactly("PO");
    }

    @Test
    void doitRendreUnResultatImmuable() {
        // Arrange
        List<ResultatConsommation.Ligne> lignes = new ArrayList<>();

        // Act
        ResultatConsommation resultat = new ResultatConsommation(0, JeuReferenceDomaine.indicateurs("0.00 0 0 - - - 0 0"),
                lignes, List.of());

        // Assert
        assertThat(resultat.lignes()).isEmpty();
        assertThat(resultat.nonCalculables()).isEmpty();
    }

    @Test
    void doitConvertirDansLeSensDefini() {
        // Act
        Optional<BigDecimal> grammes = JeuReferenceDomaine.CONVERSIONS.convertir(new BigDecimal("1250"), "MG", "G");

        // Assert
        assertThat(grammes).contains(new BigDecimal("1.250"));
    }

    @Test
    void doitConvertirDansLeSensInverseParLInverseDuFacteur() {
        // Arrange
        TableConversions conversions = new TableConversions(List.of(new TableConversions.Conversion("A", "B",
                new BigDecimal("3"))));

        // Act
        Optional<BigDecimal> inverse = conversions.convertir(BigDecimal.ONE, "B", "A");

        // Assert
        assertThat(inverse).contains(new BigDecimal("0.3333333333333333333333333333333333"));
    }

    @Test
    void doitConvertirLesGrammesEnMilligrammes() {
        // Act
        Optional<BigDecimal> milligrammes = JeuReferenceDomaine.CONVERSIONS.convertir(new BigDecimal("1.5"), "G", "MG");

        // Assert
        assertThat(milligrammes).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("1500"));
    }

    @Test
    void doitLaisserInchangeeUneQuantiteDeMemeUnite() {
        // Act
        Optional<BigDecimal> quantite = TableConversions.vide().convertir(new BigDecimal("2.50"), "G", "G");

        // Assert
        assertThat(quantite).contains(new BigDecimal("2.50"));
    }

    @Test
    void doitNeDeduireAucuneConversionParTransitivite() {
        // Arrange
        TableConversions conversions = new TableConversions(List.of(
                new TableConversions.Conversion("MCG", "MG", new BigDecimal("0.001")),
                new TableConversions.Conversion("MG", "G", new BigDecimal("0.001"))));

        // Act
        Optional<BigDecimal> grammes = conversions.convertir(BigDecimal.ONE, "MCG", "G");

        // Assert
        assertThat(grammes).isEmpty();
    }

    @Test
    void doitChoisirLaConversionDeLaPaireDemandee() {
        // Arrange
        TableConversions conversions = new TableConversions(List.of(
                new TableConversions.Conversion("MG", "G", new BigDecimal("0.001")),
                new TableConversions.Conversion("UI", "MU", new BigDecimal("0.000001")),
                new TableConversions.Conversion("MCG", "MG", new BigDecimal("0.001"))));

        // Act
        Optional<BigDecimal> unites = conversions.convertir(new BigDecimal("2000000"), "UI", "MU");

        // Assert
        assertThat(unites).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("2"));
        assertThat(conversions.convertir(BigDecimal.ONE, "MG", "MCG")).hasValueSatisfying(valeur ->
                assertThat(valeur).isEqualByComparingTo("1000"));
        assertThat(conversions.convertir(BigDecimal.ONE, "G", "MCG")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"100, 22, 4545.45", "1, 3, 333.33", "2, 3, 666.67", "1, 8, 125.00", "5, 4000, 1.25", "1, 1600, 0.63",
        "0, 9, 0.00"})
    void doitRapporterAuxMilleJoursPresenceArrondiUneFoisAuCentieme(String numerateur, long jours, String attendu) {
        // Act
        Optional<BigDecimal> taux = Taux.pour1000(new BigDecimal(numerateur), jours);

        // Assert
        assertThat(taux).contains(new BigDecimal(attendu));
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void doitTaireLeTauxSansJourPresence(long jours) {
        // Act
        Optional<BigDecimal> taux = Taux.pour1000(BigDecimal.TEN, jours);

        // Assert
        assertThat(taux).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"1.625, 1.63", "1.624999, 1.62", "0.005, 0.01", "9.1011904761, 9.10", "4, 4.00"})
    void doitArrondirLeNumerateurDDDAuCentiemeDemiSuperieur(String valeur, String attendu) {
        // Act
        BigDecimal arrondi = Taux.auCentieme(new BigDecimal(valeur));

        // Assert
        assertThat(arrondi).isEqualTo(new BigDecimal(attendu));
    }

    @Test
    void doitRefuserUneValorisationAvecNombreEtMotif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Valorisation(Optional.of(BigDecimal.ONE),
                Optional.of(MotifNonCalculable.DDD_ABSENTE))).withMessage("nombre ou motif");
    }

    @Test
    void doitRefuserUneValorisationSansNombreNiMotif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Valorisation(Optional.empty(), Optional.empty()))
                .withMessage("nombre ou motif");
    }

    @Test
    void doitCopierLesAxesDeLaDemande() {
        // Arrange
        Set<AxeRegroupement> axes = EnumSet.of(AxeRegroupement.VOIE, AxeRegroupement.UNITE);

        // Act
        DemandeConsommation demande = new DemandeConsommation(JeuReferenceDomaine.PERIODE, FiltresConsommation.aucun(), axes);

        // Assert
        assertThat(demande.axes()).containsExactlyInAnyOrder(AxeRegroupement.UNITE, AxeRegroupement.VOIE);
        assertThat(new DemandeConsommation(JeuReferenceDomaine.PERIODE, FiltresConsommation.aucun(), Set.of()).axes())
                .isEmpty();
    }

    @Test
    void doitRendreUneMoleculeSansClasseNiDddPourUnCodeHorsReferentiel() {
        // Arrange
        SourcesCalcul sources = JeuReferenceDomaine.sources();

        // Act
        Molecule inconnue = sources.molecule("INCONNU");

        // Assert
        assertThat(inconnue).isEqualTo(new Molecule("INCONNU", Optional.empty(), Optional.empty(), List.of()));
        assertThat(sources.molecule("AMOX").codeAtc()).contains("J01CA04");
    }

    @Test
    void doitPorterLesDeuxFenetresDeLEpisode() {
        // Arrange
        FenetreInfection fenetre = new FenetreInfection(JOUR, 1, 1);
        FenetreAntibiotiques vide = new FenetreAntibiotiques(fenetre.avant(), 0, List.of());

        // Act
        AntibiotiquesInfection antibiotiques = new AntibiotiquesInfection(fenetre, vide, vide);

        // Assert
        assertThat(antibiotiques.avant()).isEqualTo(antibiotiques.pendant());
    }

    @Test
    void doitNommerLesRefusParDesCodesStables() {
        // Act
        List<String> codes = List.of(new VolumeDepasse().code(), new PatientIntrouvable().code(),
                new ConversionDejaDefinie().code());

        // Assert
        assertThat(codes).containsExactly("consommation.volume.depasse", "consommation.patient.introuvable",
                "consommation.conversion.deja-definie");
    }

    private static Set<String> codes(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> "C" + rang).collect(Collectors.toSet());
    }

    private static Set<UUID> uuids(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> new UUID(0, rang))
                .collect(Collectors.toSet());
    }

    @Test
    void doitIdentifierUnMedecinParSonSeulIdentifiant() {
        // Arrange
        Medecin nomme = new Medecin("1234567", Optional.of("Tremblay, Anne"));

        // Act
        Medecin sansNom = new Medecin("1234567", Optional.empty());

        // Assert
        assertThat(sansNom).isEqualTo(nomme).hasSameHashCodeAs(nomme).isNotEqualTo(new Medecin("7654321", Optional.of("Tremblay, Anne")))
                .isNotEqualTo((Object) "1234567");
    }
}
