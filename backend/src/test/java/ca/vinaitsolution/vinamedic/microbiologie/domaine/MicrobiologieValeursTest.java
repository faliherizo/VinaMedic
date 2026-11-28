package ca.vinaitsolution.vinamedic.microbiologie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.InterpretationIllisible;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.SensibiliteEnDouble;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Sensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique.PRELEVEMENT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Objets valeur du module microbiologie (VM-05). */
class MicrobiologieValeursTest {

    private static final VersionAntibiogramme.Constats REFERENCE = AntibiogrammeFabrique.constats(PRELEVEMENT,
            AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S));

    @ParameterizedTest
    @ValueSource(strings = {"1", "1.2", "ISO_A-3"})
    void doitAccepterUnNumeroDIsolatLisible(String numero) {
        // Act
        NumeroIsolat isolat = new NumeroIsolat(numero);

        // Assert
        assertThat(isolat.valeur()).isEqualTo(numero);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"1^2", "123456789012345678901"})
    void doitRefuserUnNumeroDIsolatIllisible(String numero) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroIsolat(numero))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("numeroIsolat", NumeroIsolat.ILLISIBLE));
    }

    @ParameterizedTest(name = "[{0}] / [{1}]")
    @CsvSource(nullValues = "NUL", value = {"NUL,L-1", "' ',L-1", "SIL-P,NUL", "SIL-P,' '",
            "1234567890123456789012345678901,L-1", "SIL-P,123456789012345678901234567890123456789012345678901"})
    void doitRefuserUneOrigineInvalide(String systeme, String identifiant) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new OrigineAntibiogramme(systeme, identifiant))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("origine", OrigineAntibiogramme.INVALIDE));
    }

    @Test
    void doitAccepterUneOrigineAuxLongueursMaximales() {
        // Act
        OrigineAntibiogramme origine = new OrigineAntibiogramme("S".repeat(30), "L".repeat(50));

        // Assert
        assertThat(origine.identifiant()).hasSize(50);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"pip-tazo", "-PIP"})
    void doitRefuserUnCodeDAntimicrobienMalForme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeAntimicrobien(code))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("antimicrobien", CodeAntimicrobien.INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"<=0.5", ">=32", "<1", ">4", "=1", "16", "123456.1234"})
    void doitLireUneValeurMesuree(String texte) {
        // Act
        Optional<ValeurMesuree> valeur = ValeurMesuree.lire(texte);

        // Assert
        assertThat(valeur).contains(new ValeurMesuree(texte));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"S", "0,5", "1234567", "0.12345", "≤0.5"})
    void doitTenirUneValeurMalFormeePourAbsente(String texte) {
        // Act
        Optional<ValeurMesuree> valeur = ValeurMesuree.lire(texte);

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitRefuserDeConstruireUneValeurMalFormee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ValeurMesuree("S"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"S", "I", "R"})
    void doitLireLesInterpretationsDeLaNorme(String code) {
        // Act
        Interpretation interpretation = Interpretation.lire(code);

        // Assert
        assertThat(interpretation.name()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"s", "SDD", "NS", "A"})
    void doitRefuserUneInterpretationIllisible(String code) {
        // Act & Assert
        assertThatExceptionOfType(InterpretationIllisible.class).isThrownBy(() -> Interpretation.lire(code))
                .extracting(InterpretationIllisible::code).isEqualTo(InterpretationIllisible.CODE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PRELIMINAIRE", "FINAL", "CORRIGE"})
    void doitLireUnStatutTransmis(String texte) {
        // Act
        StatutAntibiogramme statut = StatutAntibiogramme.lire(texte);

        // Assert
        assertThat(statut.name()).isEqualTo(texte);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"P", "final", "RETIRE"})
    void doitRefuserUnStatutInconnu(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> StatutAntibiogramme.lire(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("statut", StatutAntibiogramme.INVALIDE));
    }

    @Test
    void doitLireUneInstallationTransmise() {
        // Act
        InstallationRef installation = InstallationRef.lire(AntibiogrammeFabrique.INSTALLATION.toString());

        // Assert
        assertThat(installation.valeur()).isEqualTo(AntibiogrammeFabrique.INSTALLATION);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"HULL", "0f000000-0000-4000-8000-0000000000c1-x"})
    void doitRefuserUneInstallationMalFormee(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> InstallationRef.lire(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("installationId", InstallationRef.INVALIDE));
    }

    @ParameterizedTest
    @CsvSource({"PRELIMINAIRE,false", "FINAL,true", "CORRIGE,true", "RETIRE,true"})
    void doitDireSiLeStatutEstDefinitif(StatutAntibiogramme statut, boolean attendu) {
        // Act
        boolean estDefinitif = statut.estDefinitif();

        // Assert
        assertThat(estDefinitif).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NUL", value = {"mg/L,mg/L", "NUL,NUL", "'',NUL", "mg|L,NUL", "123456789012345678901,NUL"})
    void doitRetenirUneUniteDeFormeSure(String texte, String attendue) {
        // Act
        Optional<String> unite = Sensibilite.unite(texte);

        // Assert
        assertThat(unite).isEqualTo(Optional.ofNullable(attendue));
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NUL", value = {"MIC,MIC", "KB_DISK-1,KB_DISK-1", "NUL,NUL", "'',NUL", "E test,NUL"})
    void doitRetenirUneMethodeDeFormeDeCode(String texte, String attendue) {
        // Act
        Optional<String> methode = Sensibilite.methode(texte);

        // Assert
        assertThat(methode).isEqualTo(Optional.ofNullable(attendue));
    }

    @Test
    void doitRefuserUneLigneDUniteMalFormee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Sensibilite(new CodeAntimicrobien("VANCO"), Interpretation.S,
                Optional.empty(), Optional.of("mg|L"), Optional.empty()));
    }

    @Test
    void doitRefuserUneLigneDeMethodeMalFormee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Sensibilite(new CodeAntimicrobien("VANCO"), Interpretation.S,
                Optional.empty(), Optional.empty(), Optional.of("E test")));
    }

    @Test
    void doitAccepterUneLigneSansValeurNiUniteNiMethode() {
        // Act
        Sensibilite ligne = new Sensibilite(new CodeAntimicrobien("VANCO"), Interpretation.I, Optional.empty(), Optional.empty(),
                Optional.empty());

        // Assert
        assertThat(ligne.interpretation()).isEqualTo(Interpretation.I);
    }

    @Test
    void doitRefuserUneVersionSansLigneQuiNEstPasUnRetrait() {
        // Arrange
        VersionAntibiogramme.Constats vides = new VersionAntibiogramme.Constats(UUID.randomUUID(), UUID.randomUUID(),
                Optional.empty(), PRELEVEMENT, List.of());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new VersionAntibiogramme(1, StatutAntibiogramme.FINAL, vides,
                Instant.EPOCH));
    }

    @Test
    void doitRefuserUnRetraitQuiPorteDesLignes() {
        // Arrange
        VersionAntibiogramme.Constats constats = AntibiogrammeFabrique.constats(PRELEVEMENT,
                AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new VersionAntibiogramme(2, StatutAntibiogramme.RETIRE, constats,
                Instant.EPOCH));
    }

    @Test
    void doitRefuserDeuxFoisLeMemeAntimicrobienParLaMemeMethode() {
        // Arrange
        Sensibilite ligne = AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S);

        // Act & Assert
        assertThatExceptionOfType(SensibiliteEnDouble.class).isThrownBy(() -> AntibiogrammeFabrique.constats(PRELEVEMENT, ligne,
                ligne)).extracting(SensibiliteEnDouble::code).isEqualTo(SensibiliteEnDouble.CODE);
    }

    @Test
    void doitAccepterUnAntimicrobienTestePardeuxMethodes() {
        // Arrange
        Sensibilite cmi = AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S);
        Sensibilite diffusion = new Sensibilite(new CodeAntimicrobien("VANCO"), Interpretation.S, Optional.empty(),
                Optional.empty(), Optional.of("KB"));

        // Act
        VersionAntibiogramme.Constats constats = AntibiogrammeFabrique.constats(PRELEVEMENT, cmi, diffusion);

        // Assert
        assertThat(constats.sensibilites()).hasSize(2);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("constatsDifferents")
    void doitDistinguerDesConstatsQuiDifferent(String difference, VersionAntibiogramme.Constats autre) {
        // Arrange
        VersionAntibiogramme.Constats reference = REFERENCE;

        // Act
        boolean estEquivalent = reference.estEquivalentA(autre);

        // Assert
        assertThat(estEquivalent).isFalse();
    }

    @Test
    void doitRefuserDesConstatsDePlusDeDeuxCentsLignes() {
        // Arrange
        List<Sensibilite> lignes = Collections.nCopies(VersionAntibiogramme.SENSIBILITES_MAXIMALES + 1,
                AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new VersionAntibiogramme.Constats(UUID.randomUUID(),
                UUID.randomUUID(), Optional.empty(), PRELEVEMENT, lignes));
    }

    @Test
    void doitAccepterDeuxCentsLignes() {
        // Arrange
        List<Sensibilite> lignes = Stream.iterate(1, rang -> rang + 1).limit(VersionAntibiogramme.SENSIBILITES_MAXIMALES)
                .map(rang -> AntibiogrammeFabrique.sensibilite("ATB" + rang, Interpretation.S)).toList();

        // Act
        VersionAntibiogramme.Constats constats = new VersionAntibiogramme.Constats(UUID.randomUUID(), UUID.randomUUID(),
                Optional.empty(), PRELEVEMENT, lignes);

        // Assert
        assertThat(constats.sensibilites()).hasSize(200);
    }

    @Test
    void doitRefuserUnNumeroDeVersionNul() {
        // Arrange
        VersionAntibiogramme.Constats constats = AntibiogrammeFabrique.constats(PRELEVEMENT,
                AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new VersionAntibiogramme(0, StatutAntibiogramme.FINAL, constats,
                Instant.EPOCH));
    }

    static Stream<Arguments> constatsDifferents() {
        return Stream.of(
                Arguments.of("organisme", new VersionAntibiogramme.Constats(UUID.randomUUID(), REFERENCE.typeSpecimen(),
                        REFERENCE.sejour(), PRELEVEMENT, REFERENCE.sensibilites())),
                Arguments.of("spécimen", new VersionAntibiogramme.Constats(REFERENCE.organisme(), UUID.randomUUID(),
                        REFERENCE.sejour(), PRELEVEMENT, REFERENCE.sensibilites())),
                Arguments.of("séjour", new VersionAntibiogramme.Constats(REFERENCE.organisme(), REFERENCE.typeSpecimen(),
                        Optional.of(UUID.randomUUID()), PRELEVEMENT, REFERENCE.sensibilites())),
                Arguments.of("prélèvement", new VersionAntibiogramme.Constats(REFERENCE.organisme(), REFERENCE.typeSpecimen(),
                        REFERENCE.sejour(), PRELEVEMENT.plusMinutes(1), REFERENCE.sensibilites())),
                Arguments.of("lignes", REFERENCE.sansLigne()));
    }

    @ParameterizedTest(name = "{0} / {1} : {2}")
    @CsvSource({"FINAL,S,true", "CORRIGE,S,false", "FINAL,R,false"})
    void doitComparerLeContenuDUneReception(StatutAntibiogramme statut, Interpretation interpretation, boolean attendu) {
        // Arrange
        VersionAntibiogramme version = new VersionAntibiogramme(1, StatutAntibiogramme.FINAL, AntibiogrammeFabrique.constats(
                PRELEVEMENT, AntibiogrammeFabrique.sensibilite("VANCO", Interpretation.S)), Instant.EPOCH);
        VersionAntibiogramme.Reception reception = AntibiogrammeFabrique.reception(statut, AntibiogrammeFabrique.constats(PRELEVEMENT,
                AntibiogrammeFabrique.sensibilite("VANCO", interpretation)));

        // Act
        boolean estIdentique = version.aLeMemeContenu(reception);

        // Assert
        assertThat(estIdentique).isEqualTo(attendu);
    }
}
