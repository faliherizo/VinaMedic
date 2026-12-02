package ca.vinaitsolution.vinamedic.laboratoire.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.ParametresLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrectionAttendue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrespondanceAbsente;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.HistoriqueTropVolumineux;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ParametresIncomplets;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.PatientDifferent;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ReceptionConcurrente;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.VersionsEpuisees;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Classement;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.CodesObservation;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Mesure;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ObservationRecue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Objets valeur, paramètres et exceptions du laboratoire (ST-01 bis, règles 1, 2, 5). */
class LaboratoireValeursTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final CatalogueRef catalogue = new CatalogueRef(UUID.randomUUID());

    @Test
    void doitPartirDeParametresSansDesignation() {
        // Act
        ParametresLaboratoire initiaux = ParametresLaboratoire.initiaux(locataire);

        // Assert
        assertThat(initiaux.locataire()).isEqualTo(locataire);
        assertThat(initiaux.designation()).isEqualTo(new ParametresLaboratoire.Designation(Optional.empty(), Optional.empty(),
                CodesObservation.aucun()));
    }

    @Test
    void doitExigerLeCatalogueDesSpecimensDesigne() {
        // Arrange
        ParametresLaboratoire initiaux = ParametresLaboratoire.initiaux(locataire);

        // Act & Assert
        assertThatExceptionOfType(ParametresIncomplets.class).isThrownBy(initiaux::exigerCatalogueSpecimens)
                .extracting(ParametresIncomplets::code).isEqualTo("laboratoire.parametres.incomplets");
    }

    @Test
    void doitExigerLeCatalogueDesOrganismesDesigne() {
        // Arrange
        ParametresLaboratoire initiaux = ParametresLaboratoire.initiaux(locataire);

        // Act & Assert
        assertThatExceptionOfType(ParametresIncomplets.class).isThrownBy(initiaux::exigerCatalogueOrganismes);
    }

    @Test
    void doitRendreLesCataloguesDesignes() {
        // Arrange
        CatalogueRef organismes = new CatalogueRef(UUID.randomUUID());
        ParametresLaboratoire parametres = ParametresLaboratoire.initiaux(locataire);

        // Act
        parametres.designer(new ParametresLaboratoire.Designation(Optional.of(catalogue), Optional.of(organismes),
                CodesObservation.aucun()));

        // Assert
        assertThat(parametres.exigerCatalogueSpecimens()).isEqualTo(catalogue);
        assertThat(parametres.exigerCatalogueOrganismes()).isEqualTo(organismes);
    }

    @Test
    void doitRetenirLesSeulesObservationsDOrganisme() {
        // Arrange
        ParametresLaboratoire parametres = new ParametresLaboratoire(locataire, new ParametresLaboratoire.Designation(
                Optional.empty(), Optional.of(catalogue), new CodesObservation(List.of("11475-1", "ORG"))));
        List<ObservationRecue> observations = List.of(new ObservationRecue("11475-1", "MRSA"),
                new ObservationRecue("GRAM", "GPC"), new ObservationRecue("ORG", "VRE"));

        // Act
        List<String> organismes = parametres.organismesParmi(observations);

        // Assert
        assertThat(organismes).containsExactly("MRSA", "VRE");
    }

    @Test
    void doitReconnaitreUnCodeDObservationListe() {
        // Arrange
        CodesObservation codes = new CodesObservation(List.of("11475-1", "ORG.LOCAL_2"));

        // Act
        boolean contient = codes.contient("ORG.LOCAL_2");

        // Assert
        assertThat(contient).isTrue();
        assertThat(codes.contient("11475")).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("codesInvalides")
    void doitRefuserDesCodesDObservationInvalides(String cas, List<String> codes) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodesObservation(codes))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("codesObservationOrganisme", "laboratoire.parametres.codes-invalides"));
    }

    static Stream<Arguments> codesInvalides() {
        return Stream.of(
                Arguments.of("trop nombreux", Stream.iterate(1, rang -> rang + 1).limit(CodesObservation.MAXIMUM + 1)
                        .map(rang -> "C" + rang).toList()),
                Arguments.of("en double", List.of("ORG", "ORG")),
                Arguments.of("vide", List.of("")),
                Arguments.of("trop long", List.of("X".repeat(41))),
                Arguments.of("caractère interdit", List.of("ORG ISOLE")));
    }

    @Test
    void doitAccepterVingtCodesDistincts() {
        // Arrange
        List<String> vingt = Stream.iterate(1, rang -> rang + 1).limit(CodesObservation.MAXIMUM).map(rang -> "C" + rang)
                .toList();

        // Act
        CodesObservation codes = new CodesObservation(vingt);

        // Assert
        assertThat(codes.codes()).hasSize(CodesObservation.MAXIMUM);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("originesInvalides")
    void doitRefuserUneOrigineInvalide(String cas, String systeme, String identifiant, String champ) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new OrigineResultat(systeme, identifiant))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp(champ, "laboratoire.resultat.origine-invalide"));
    }

    static Stream<Arguments> originesInvalides() {
        return Stream.of(
                Arguments.of("système absent", null, "L-1", "systemeSource"),
                Arguments.of("système en minuscules", "sil-p", "L-1", "systemeSource"),
                Arguments.of("identifiant absent", "SIL-P", null, "identifiantSource"),
                Arguments.of("identifiant blanc", "SIL-P", " ", "identifiantSource"),
                Arguments.of("identifiant trop long", "SIL-P", "L".repeat(OrigineResultat.LONGUEUR_IDENTIFIANT + 1),
                        "identifiantSource"));
    }

    @Test
    void doitAccepterUnIdentifiantDeLongueurMaximale() {
        // Act
        OrigineResultat origine = new OrigineResultat("SIL-P", "L".repeat(OrigineResultat.LONGUEUR_IDENTIFIANT));

        // Assert
        assertThat(origine.identifiant()).hasSize(OrigineResultat.LONGUEUR_IDENTIFIANT);
    }

    @Test
    void doitDistinguerLeStatutPreliminaireDesStatutsDefinitifs() {
        // Act
        boolean preliminaire = StatutResultat.PRELIMINAIRE.estDefinitif();

        // Assert
        assertThat(preliminaire).isFalse();
        assertThat(StatutResultat.FINAL.estDefinitif()).isTrue();
        assertThat(StatutResultat.CORRIGE.estDefinitif()).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource({"nullitesDesValeurs", "nullitesDesAgregats"})
    void doitRefuserUneValeurObligatoireAbsente(String cas, ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<Arguments> nullitesDesValeurs() {
        VersionResultat.Constats constats = LaboratoireFabrique.version(StatutResultat.FINAL).constats();
        return Stream.of(
                Arguments.of("résultat", (ThrowingCallable) () -> new ResultatId(null)),
                Arguments.of("patient", (ThrowingCallable) () -> new PatientRef(null)),
                Arguments.of("séjour", (ThrowingCallable) () -> new SejourRef(null)),
                Arguments.of("valeur", (ThrowingCallable) () -> new ValeurRef(null)),
                Arguments.of("catalogue", (ThrowingCallable) () -> new CatalogueRef(null)),
                Arguments.of("observation sans code", (ThrowingCallable) () -> new ObservationRecue(null, "MRSA")),
                Arguments.of("observation sans valeur", (ThrowingCallable) () -> new ObservationRecue("ORG", null)),
                Arguments.of("spécimen", (ThrowingCallable) () -> new VersionResultat.Constats(null,
                        LaboratoireFabrique.PRELEVEMENT, List.of())),
                Arguments.of("prélèvement", (ThrowingCallable) () -> new VersionResultat.Constats(
                        LaboratoireFabrique.HEMOCULTURE, null, List.of())),
                Arguments.of("statut", (ThrowingCallable) () -> new VersionResultat(null, Optional.empty(), constats,
                        LaboratoireFabrique.RECEPTION)),
                Arguments.of("séjour facultatif", (ThrowingCallable) () -> new VersionResultat(StatutResultat.FINAL, null,
                        constats, LaboratoireFabrique.RECEPTION)),
                Arguments.of("constats", (ThrowingCallable) () -> new VersionResultat(StatutResultat.FINAL,
                        Optional.empty(), null, LaboratoireFabrique.RECEPTION)),
                Arguments.of("réception", (ThrowingCallable) () -> new VersionResultat(StatutResultat.FINAL,
                        Optional.empty(), constats, null)));
    }

    static Stream<Arguments> nullitesDesAgregats() {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresLaboratoire.Designation designation = ParametresLaboratoire.initiaux(locataire).designation();
        Resultat.Rattachement rattachement = new Resultat.Rattachement(new PatientRef(UUID.randomUUID()),
                new OrigineResultat("SIL-P", "L-1"));
        List<VersionResultat> versions = List.of(LaboratoireFabrique.version(StatutResultat.FINAL));
        return Stream.of(
                Arguments.of("rattachement sans patient", (ThrowingCallable) () -> new Resultat.Rattachement(null,
                        new OrigineResultat("SIL-P", "L-1"))),
                Arguments.of("rattachement sans origine", (ThrowingCallable) () -> new Resultat.Rattachement(
                        new PatientRef(UUID.randomUUID()), null)),
                Arguments.of("id du résultat", (ThrowingCallable) () -> new Resultat(null, locataire, rattachement,
                        versions)),
                Arguments.of("tenant du résultat", (ThrowingCallable) () -> new Resultat(
                        new ResultatId(UUID.randomUUID()), null, rattachement, versions)),
                Arguments.of("rattachement du résultat", (ThrowingCallable) () -> new Resultat(
                        new ResultatId(UUID.randomUUID()), locataire, null, versions)),
                Arguments.of("désignation sans spécimens", (ThrowingCallable) () -> new ParametresLaboratoire.Designation(
                        null, Optional.empty(), CodesObservation.aucun())),
                Arguments.of("désignation sans organismes", (ThrowingCallable) () -> new ParametresLaboratoire.Designation(
                        Optional.empty(), null, CodesObservation.aucun())),
                Arguments.of("désignation sans codes", (ThrowingCallable) () -> new ParametresLaboratoire.Designation(
                        Optional.empty(), Optional.empty(), null)),
                Arguments.of("paramètres sans tenant", (ThrowingCallable) () -> new ParametresLaboratoire(null,
                        designation)),
                Arguments.of("paramètres sans désignation", (ThrowingCallable) () -> new ParametresLaboratoire(locataire,
                        null)),
                Arguments.of("nouvelle désignation", (ThrowingCallable) () -> ParametresLaboratoire.initiaux(locataire)
                        .designer(null)));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("exceptions")
    void doitPorterUnCodeStable(ExceptionMetier exception, String code) {
        // Act
        String porte = exception.code();

        // Assert
        assertThat(porte).isEqualTo(code);
    }

    static Stream<Arguments> exceptions() {
        return Stream.of(
                Arguments.of(new CorrectionAttendue(), "laboratoire.resultat.correction-attendue"),
                Arguments.of(new PatientDifferent(), "laboratoire.resultat.patient-different"),
                Arguments.of(new VersionsEpuisees(), "laboratoire.resultat.versions-epuisees"),
                Arguments.of(new ReceptionConcurrente(), "laboratoire.resultat.reception-concurrente"),
                Arguments.of(CorrespondanceAbsente.specimen(), "laboratoire.correspondance.specimen-absente"),
                Arguments.of(CorrespondanceAbsente.organisme(), "laboratoire.correspondance.organisme-absente"),
                Arguments.of(new HistoriqueTropVolumineux(), "laboratoire.historique.limite-depassee"));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"12", "<5", "<=0.5", ">=200", ">1", "=7.25", "123456.1234"})
    void doitLireUneValeurMesureeBienFormee(String texte) {
        // Act
        Optional<ValeurMesuree> valeur = ValeurMesuree.lire(texte);

        // Assert
        assertThat(valeur).hasValueSatisfying(lue -> assertThat(lue.valeur()).isEqualTo(texte));
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"", "hémolysé", "1,5", "1234567", "1.12345", "<<5", "5 mg", "-1"})
    void doitTaireUneValeurMesureeMalFormee(String texte) {
        // Act
        Optional<ValeurMesuree> valeur = ValeurMesuree.lire(texte);

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitTaireUneValeurMesureeAbsente() {
        // Act
        Optional<ValeurMesuree> valeur = ValeurMesuree.lire(null);

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitRefuserDeConstruireUneValeurMesureeMalFormee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ValeurMesuree("environ 5"));
    }

    @Test
    void doitDonnerLeNombreSansSonComparateur() {
        // Arrange
        ValeurMesuree valeur = new ValeurMesuree("<=0.5");

        // Act
        BigDecimal nombre = valeur.nombre();

        // Assert
        assertThat(nombre).isEqualByComparingTo("0.5");
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"mg/L", "µmol/L", "10*9/L", "12345678901234567890"})
    void doitRetenirUneUniteBienFormee(String texte) {
        // Act
        Optional<String> unite = Mesure.unite(texte);

        // Assert
        assertThat(unite).contains(texte);
    }

    @ParameterizedTest(name = "« {0} »")
    @ValueSource(strings = {"", "mg|L", "mg^L", "mg~L", "mg\\L", "mg&L", "123456789012345678901"})
    void doitTaireUneUniteMalFormee(String texte) {
        // Act
        Optional<String> unite = Mesure.unite(texte);

        // Assert
        assertThat(unite).isEmpty();
    }

    @Test
    void doitTaireUneUniteAbsente() {
        // Act
        Optional<String> unite = Mesure.unite(null);

        // Assert
        assertThat(unite).isEmpty();
    }

    @Test
    void doitRefuserUneMesureDontLUniteEstMalFormee() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Mesure(LaboratoireFabrique.SARM, new ValeurMesuree("1"),
                Optional.of("a|b")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nullitesDesMesures")
    void doitRefuserUneMesureIncomplete(String cas, ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<Arguments> nullitesDesMesures() {
        ValeurMesuree valeur = new ValeurMesuree("1");
        return Stream.of(
                Arguments.of("analyse", (ThrowingCallable) () -> new Mesure(null, valeur, Optional.empty())),
                Arguments.of("valeur", (ThrowingCallable) () -> new Mesure(LaboratoireFabrique.SARM, null, Optional.empty())),
                Arguments.of("unité facultative", (ThrowingCallable) () -> new Mesure(LaboratoireFabrique.SARM, valeur, null)));
    }

    @Test
    void doitRefuserPlusDeCentMesuresDansUneVersion() {
        // Arrange
        List<Mesure> mesures = Stream.generate(() -> new Mesure(LaboratoireFabrique.SARM, new ValeurMesuree("1"),
                Optional.<String>empty())).limit(101).toList();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new VersionResultat.Constats(LaboratoireFabrique.HEMOCULTURE,
                LaboratoireFabrique.PRELEVEMENT, List.of(), mesures));
    }

    @Test
    void doitLaisserSansClassementDesConstatsSansDesignation() {
        // Act
        VersionResultat.Constats constats = LaboratoireFabrique.version(StatutResultat.FINAL).constats();

        // Assert
        assertThat(constats.classement()).isEqualTo(Classement.AUCUN);
        assertThat(constats.mesures()).isEmpty();
    }

    @ParameterizedTest(name = "culture={0}, parent={1} → à part entière={2}")
    @CsvSource({"true,,true", "true,L-1,false", "false,,false", "false,L-1,false"})
    void doitNeTenirPourCultureAPartEntiereQuUneCultureSansParent(boolean estCulture, String parent, boolean attendu) {
        // Arrange
        Classement classement = new Classement(estCulture, Optional.ofNullable(parent));

        // Act
        boolean aPartEntiere = classement.estCultureAPartEntiere();

        // Assert
        assertThat(aPartEntiere).isEqualTo(attendu);
    }

    @Test
    void doitRetenirLesEvenementsDuClassementSansDoublonEtAucunParDefaut() {
        // Arrange
        ValeurRef toxine = new ValeurRef(UUID.randomUUID());

        // Act
        Classement classement = new Classement(false, Optional.empty(), List.of(toxine, toxine));

        // Assert
        assertThat(classement.evenements()).containsExactly(toxine);
        assertThat(Classement.AUCUN.evenements()).isEmpty();
    }

    @Test
    void doitRefuserPlusDeVingtEvenements() {
        // Arrange
        List<ValeurRef> vingtEtUn = IntStream.range(0, 21).mapToObj(rang -> new ValeurRef(UUID.randomUUID())).toList();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Classement(false, Optional.empty(), vingtEtUn));
    }

    @Test
    void doitExigerLeParentFacultatifDuClassement() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Classement(true, null));
    }

    @Test
    void doitExigerLeClassementDesConstats() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new VersionResultat.Constats(LaboratoireFabrique.HEMOCULTURE,
                LaboratoireFabrique.PRELEVEMENT, List.of(), List.of(), null));
    }

    @Test
    void doitCopierLesOrganismesDesConstats() {
        // Arrange
        List<ValeurRef> organismes = new ArrayList<>(List.of(LaboratoireFabrique.SARM));
        VersionResultat.Constats constats = new VersionResultat.Constats(LaboratoireFabrique.HEMOCULTURE,
                LaboratoireFabrique.PRELEVEMENT, organismes);

        // Act
        organismes.clear();

        // Assert
        assertThat(constats.organismes()).containsExactly(LaboratoireFabrique.SARM);
    }
}
