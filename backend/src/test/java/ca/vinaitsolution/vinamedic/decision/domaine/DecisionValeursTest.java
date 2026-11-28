package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.CodeRegleDejaUtilise;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.PrioritesNonDesignees;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ReglesTropNombreuses;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Cible;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CodeRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.DefinitionParametre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.NatureAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ResultatAntibiogramme;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TexteBilingue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TransitionAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.AUJOURDHUI;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.MAINTENANT;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.SUGGESTION;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.contexte;
import static ca.vinaitsolution.vinamedic.decision.doublure.DecisionFabrique.prise;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Objets valeur et exceptions du module decision : chaque règle de forme et chaque code stable. */
class DecisionValeursTest {

    private static final String RAISON = "x".repeat(501);

    @ParameterizedTest
    @CsvSource(value = {"A", "duree", "-DEBUT", "AVEC ESPACE", "NUL"}, nullValues = "NUL")
    void doitRefuserUnCodeDeRegleMalForme(String code) {
        // Act & Assert
        assertThatThrownBy(() -> new CodeRegle(code)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitAdmettreUnCodeDeRegle() {
        // Act
        CodeRegle code = new CodeRegle("DUREE_CARBA-2");

        // Assert
        assertThat(code.valeur()).isEqualTo("DUREE_CARBA-2");
    }

    static Stream<Arguments> textesInvalides() {
        Map<String, String> vide = new HashMap<>();
        vide.put("fr-CA", null);
        return Stream.of(Arguments.of((Object) null), Arguments.of(Map.of("en-CA", "Only")), Arguments.of(Map.of("fr-CA", "a",
                "es-ES", "b")), Arguments.of(Map.of("fr-CA", " ")), Arguments.of(Map.of("fr-CA", "trop long")), Arguments.of(vide));
    }

    @ParameterizedTest
    @MethodSource("textesInvalides")
    void doitRefuserUnTexteBilingueInvalideSurSonChamp(Map<String, String> texte) {
        // Act & Assert
        assertThatThrownBy(() -> TexteBilingue.lire("suggestion", 5, texte)).isInstanceOfSatisfying(ValidationEchouee.class,
                erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("suggestion", TexteBilingue.INVALIDE)));
    }

    @Test
    void doitLireUnTexteBilingue() {
        // Act
        TexteBilingue texte = TexteBilingue.lire("libelles", 20, Map.of("fr-CA", "Durée", "en-CA", "Duration"));

        // Assert
        assertThat(texte.francais()).isEqualTo("Durée");
        assertThat(texte.anglais()).contains("Duration");
        assertThat(TexteBilingue.de("Durée", Optional.empty()).anglais()).isEmpty();
    }

    static Stream<Arguments> valeursDeParametre() {
        DefinitionParametre entier = DefinitionParametre.entier("jours", true, 1, 90);
        DefinitionParametre decimal = DefinitionParametre.decimal("dose", false);
        DefinitionParametre code = DefinitionParametre.code("voie", true);
        DefinitionParametre codes = DefinitionParametre.codes("classes", false);
        DefinitionParametre molecules = DefinitionParametre.molecules("molecules", false);
        String cinquanteEtUn = IntStream.range(0, 51).mapToObj(rang -> "C" + rang).collect(Collectors.joining(","));
        return Stream.of(Arguments.of(entier, null, DefinitionParametre.OBLIGATOIRE),
                Arguments.of(decimal, null, null),
                Arguments.of(entier, "7", null),
                Arguments.of(entier, "0", DefinitionParametre.HORS_BORNES),
                Arguments.of(entier, "91", DefinitionParametre.HORS_BORNES),
                Arguments.of(entier, "7.5", DefinitionParametre.FORMAT_INVALIDE),
                Arguments.of(decimal, "0.25", null),
                Arguments.of(decimal, "1,5", DefinitionParametre.FORMAT_INVALIDE),
                Arguments.of(code, "IV", null),
                Arguments.of(code, "I V", DefinitionParametre.FORMAT_INVALIDE),
                Arguments.of(codes, "J01DH, J01XA", null),
                Arguments.of(codes, "J01DH,", DefinitionParametre.FORMAT_INVALIDE),
                Arguments.of(molecules, cinquanteEtUn, DefinitionParametre.FORMAT_INVALIDE),
                Arguments.of(molecules, "MERO", null));
    }

    @ParameterizedTest
    @MethodSource("valeursDeParametre")
    void doitVerifierChaqueFormeDeParametre(DefinitionParametre definition, String valeur, String erreurAttendue) {
        // Act
        Optional<ErreurChamp> erreur = definition.verifier(Optional.ofNullable(valeur));

        // Assert
        assertThat(erreur).isEqualTo(Optional.ofNullable(erreurAttendue).map(code -> new ErreurChamp(definition.champ(), code)));
    }

    @Test
    void doitRefuserTropDeParametres() {
        // Arrange
        Map<String, String> vingtEtUn = IntStream.range(0, 21).boxed().collect(Collectors.toMap(rang -> "p" + (char) ('a' + rang),
                rang -> "1"));

        // Act & Assert
        assertThatThrownBy(() -> new Parametres(vingtEtUn)).isInstanceOfSatisfying(ValidationEchouee.class,
                erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("parametres", Parametres.TROP_NOMBREUX)));
    }

    @Test
    void doitRefuserUnNomDeParametreMalForme() {
        // Act & Assert
        assertThatThrownBy(() -> new Parametres(Map.of("dose-max", "1"))).isInstanceOfSatisfying(ValidationEchouee.class,
                erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("parametres", Parametres.NOM_INVALIDE)));
    }

    @Test
    void doitRefuserUnNomDeParametreAbsent() {
        // Arrange
        Map<String, String> sansNom = new HashMap<>();
        sansNom.put(null, "1");

        // Act & Assert
        assertThatThrownBy(() -> new Parametres(sansNom)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUneValeurDeParametreTropLongue() {
        // Act & Assert
        assertThatThrownBy(() -> new Parametres(Map.of("motif", RAISON))).isInstanceOfSatisfying(ValidationEchouee.class,
                erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("parametres.motif",
                        Parametres.VALEUR_TROP_LONGUE)));
    }

    @Test
    void doitTenirUneValeurVideOuNullePourAbsenteEtLireLesFormesTypees() {
        // Arrange
        Map<String, String> saisis = new HashMap<>(Map.of("vide", "  ", "jours", " 7 ", "dose", "0.5", "codes", "A, B,A"));
        saisis.put("nul", null);

        // Act
        Parametres parametres = new Parametres(saisis);

        // Assert
        assertThat(parametres.valeurs()).containsOnlyKeys("jours", "dose", "codes");
        assertThat(parametres.entier("jours")).isEqualTo(7);
        assertThat(parametres.decimal("dose")).contains(new BigDecimal("0.5"));
        assertThat(parametres.codes("codes")).containsExactly("A", "B");
        assertThat(parametres.codes("absent")).isEmpty();
        assertThat(Parametres.AUCUN.valeurs()).isEmpty();
    }

    @Test
    void doitRefuserDeLireUnEntierAbsent() {
        // Act & Assert
        assertThatThrownBy(() -> Parametres.AUCUN.entier("jours")).isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest
    @CsvSource(value = {"NUL, 7", "'avec espace', 7", "URGENTE, -1", "URGENTE, 366"}, nullValues = "NUL")
    void doitRefuserUnePrioriteOuUnDelaiInvalides(String priorite, int delai) {
        // Act & Assert
        assertThatThrownBy(() -> new ContenuRegle(TypeCritere.DUREE_DEPASSEE, Parametres.AUCUN, priorite, AUJOURDHUI, SUGGESTION,
                delai, true)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitDistinguerLesEtatsOuvertsDesEtatsClosEtLaNatureDeChaqueStrategie() {
        // Act
        List<EtatAlerte> ouverts = Arrays.stream(EtatAlerte.values()).filter(EtatAlerte::estOuverte).toList();

        // Assert
        assertThat(ouverts).containsExactly(EtatAlerte.NOUVELLE, EtatAlerte.VUE, EtatAlerte.REPORTEE);
        assertThat(Arrays.stream(TypeCritere.values()).filter(type -> type.nature() == NatureAlerte.AVERTISSEMENT))
                .containsExactly(TypeCritere.PRESCRIPTION_HORS_PARAMETRES);
    }

    @Test
    void doitTenirPourDefinitifUnAntibiogrammeFinalOuCorrigeEtLireLaSensibilite() {
        // Arrange
        LocalDateTime preleve = AUJOURDHUI.atStartOfDay();

        // Act
        ResultatAntibiogramme preliminaire = new ResultatAntibiogramme(preleve, "PRELIMINAIRE", Map.of("MERO", "S"));

        // Assert
        assertThat(preliminaire.estDefinitif()).isFalse();
        assertThat(preliminaire.estSensibleA("MERO")).isTrue();
        assertThat(preliminaire.estSensibleA("VANCO")).isFalse();
        assertThat(new ResultatAntibiogramme(preleve, "FINAL", Map.of()).estDefinitif()).isTrue();
        assertThat(new ResultatAntibiogramme(preleve, "CORRIGE", Map.of()).estDefinitif()).isTrue();
    }

    @Test
    void doitTenirPourCourantesLesSeulesPrisesDHierEtDAujourdhui() {
        // Arrange
        ContexteUsager contexte = contexte(List.of(), List.of());

        // Act
        List<Boolean> courantes = Stream.of(-2, -1, 0, 1).map(decalage -> contexte.estCourante(prise("MERO",
                AUJOURDHUI.plusDays(decalage)))).toList();

        // Assert
        assertThat(courantes).containsExactly(false, true, true, false);
    }

    @Test
    void doitViserParMoleculeOuParClasseAtcOuToutSansCible() {
        // Arrange
        Prise meropenem = prise("MERO", AUJOURDHUI);

        // Act
        boolean sansCible = Cible.de(Parametres.AUCUN).vise(meropenem);

        // Assert
        assertThat(sansCible).isTrue();
        assertThat(new Cible(List.of("MERO"), List.of()).vise(meropenem)).isTrue();
        assertThat(new Cible(List.of(), List.of("J01DH")).vise(meropenem)).isTrue();
        assertThat(new Cible(List.of("VANCO"), List.of("J01XA")).vise(meropenem)).isFalse();
    }

    @Test
    void doitConsignerUneTransitionDuDepistageSansPersonne() {
        // Act
        TransitionAlerte transition = TransitionAlerte.parLeDepistage(EtatAlerte.NOUVELLE, MAINTENANT);

        // Assert
        assertThat(transition.par()).isEmpty();
        assertThat(transition.reporteeAu()).isEmpty();
        assertThat(transition.motif()).isEmpty();
    }

    static Stream<Arguments> exceptions() {
        return Stream.of(Arguments.of((Supplier<ExceptionMetier>) RegleIntrouvable::new, "decision.regle.introuvable"),
                Arguments.of((Supplier<ExceptionMetier>) CodeRegleDejaUtilise::new, "decision.regle.code-deja-utilise"),
                Arguments.of((Supplier<ExceptionMetier>) AlerteIntrouvable::new, "decision.alerte.introuvable"),
                Arguments.of((Supplier<ExceptionMetier>) PrioritesNonDesignees::new, "decision.parametres.priorites-non-designees"),
                Arguments.of((Supplier<ExceptionMetier>) ReglesTropNombreuses::new, "decision.regle.trop-nombreuses"));
    }

    @ParameterizedTest
    @MethodSource("exceptions")
    void doitPorterUnCodeStable(Supplier<ExceptionMetier> exception, String code) {
        // Act
        ExceptionMetier erreur = exception.get();

        // Assert
        assertThat(erreur.code()).isEqualTo(code);
    }
}
