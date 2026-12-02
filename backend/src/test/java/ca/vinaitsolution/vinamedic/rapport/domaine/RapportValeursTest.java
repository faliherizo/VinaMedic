package ca.vinaitsolution.vinamedic.rapport.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportExistant;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportIntrouvable;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModelesRapportComplets;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.RapportTropVolumineux;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CodeModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.LibellesRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeModele;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Objets valeur et exceptions des rapports (VM-15) : bornes de période, filtres multivalués, codes stables. */
class RapportValeursTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-06-15");

    private static String champEtCode(Supplier<?> construction) {
        try {
            construction.get();
            return "aucune erreur";
        } catch (ValidationEchouee erreur) {
            return erreur.erreurs().getFirst().champ() + ":" + erreur.erreurs().getFirst().code();
        }
    }

    private static Set<String> valeurs(int nombre) {
        return IntStream.range(0, nombre).mapToObj(rang -> "V" + rang).collect(Collectors.toSet());
    }

    @Test
    void doitLireUnTypeDeRapportParSonNom() {
        // Act
        TypeRapport type = TypeRapport.lire("RESISTANCE");

        // Assert
        assertThat(type).isEqualTo(TypeRapport.RESISTANCE);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "resistance", "MORTALITE"})
    void doitRefuserUnTypeInconnuSurSonChamp(String nom) {
        // Act
        String erreur = champEtCode(() -> TypeRapport.lire(nom));

        // Assert
        assertThat(erreur).isEqualTo("type:" + TypeRapport.INCONNU);
    }

    @Test
    void doitAdmettreUnePeriodeDe366Jours() {
        // Act
        PeriodeRapport periode = new PeriodeRapport(LocalDate.parse("2026-01-01"), LocalDate.parse("2027-01-01"));

        // Assert
        assertThat(periode.au()).isEqualTo(LocalDate.parse("2027-01-01"));
    }

    @Test
    void doitAdmettreUnePeriodeDUnJour() {
        // Act
        PeriodeRapport periode = new PeriodeRapport(AUJOURDHUI, AUJOURDHUI);

        // Assert
        assertThat(periode.du()).isEqualTo(AUJOURDHUI);
    }

    @Test
    void doitRefuserUnePeriodeDe367Jours() {
        // Act
        String erreur = champEtCode(() -> new PeriodeRapport(LocalDate.parse("2026-01-01"), LocalDate.parse("2027-01-02")));

        // Assert
        assertThat(erreur).isEqualTo("periode:" + PeriodeRapport.INVALIDE);
    }

    @Test
    void doitRefuserUnePeriodeInversee() {
        // Act
        String erreur = champEtCode(() -> new PeriodeRapport(AUJOURDHUI, AUJOURDHUI.minusDays(1)));

        // Assert
        assertThat(erreur).isEqualTo("periode:" + PeriodeRapport.INVALIDE);
    }

    @Test
    void doitRefuserUnePeriodeSansDebut() {
        // Act
        String erreur = champEtCode(() -> new PeriodeRapport(null, AUJOURDHUI));

        // Assert
        assertThat(erreur).isEqualTo("periode:" + PeriodeRapport.INVALIDE);
    }

    @Test
    void doitRefuserUnePeriodeSansFin() {
        // Act
        String erreur = champEtCode(() -> new PeriodeRapport(AUJOURDHUI, null));

        // Assert
        assertThat(erreur).isEqualTo("periode:" + PeriodeRapport.INVALIDE);
    }

    @Test
    void doitCompterAujourdhuiDansUnePeriodeGlissante() {
        // Act
        PeriodeRapport periode = PeriodeRapport.glissante(7, AUJOURDHUI);

        // Assert
        assertThat(periode).isEqualTo(new PeriodeRapport(LocalDate.parse("2026-06-09"), AUJOURDHUI));
    }

    @Test
    void doitAdmettreUnePeriodeGlissanteDe366Jours() {
        // Act
        PeriodeRapport periode = PeriodeRapport.glissante(366, AUJOURDHUI);

        // Assert
        assertThat(periode.du()).isEqualTo(AUJOURDHUI.minusDays(365));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 367})
    void doitRefuserUnePeriodeGlissanteHorsBornes(int jours) {
        // Act
        String erreur = champEtCode(() -> PeriodeRapport.glissante(jours, AUJOURDHUI));

        // Assert
        assertThat(erreur).isEqualTo("periode:" + PeriodeRapport.INVALIDE);
    }

    @Test
    void doitExigerLeJourDUnePeriodeGlissante() {
        // Act & Assert
        assertThatThrownBy(() -> PeriodeRapport.glissante(7, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitResoudreUnePeriodeFixeTelleQuelle() {
        // Arrange
        PeriodeRapport fixe = new PeriodeRapport(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-03-31"));

        // Act
        PeriodeRapport effective = PeriodeModele.fixe(fixe).resoudre(AUJOURDHUI);

        // Assert
        assertThat(effective).isEqualTo(fixe);
    }

    @Test
    void doitResoudreUnePeriodeGlissanteAuJourDExecution() {
        // Act
        PeriodeRapport effective = PeriodeModele.glissante(90).resoudre(AUJOURDHUI);

        // Assert
        assertThat(effective).isEqualTo(PeriodeRapport.glissante(90, AUJOURDHUI));
    }

    @Test
    void doitRefuserUnePeriodeDeModeleNiFixeNiGlissante() {
        // Act
        String erreur = champEtCode(() -> new PeriodeModele(Optional.empty(), Optional.empty()));

        // Assert
        assertThat(erreur).isEqualTo("periode:" + PeriodeRapport.INVALIDE);
    }

    @Test
    void doitRefuserUnePeriodeDeModeleAFoisFixeEtGlissante() {
        // Arrange
        Optional<PeriodeRapport> fixe = Optional.of(new PeriodeRapport(AUJOURDHUI, AUJOURDHUI));

        // Act
        String erreur = champEtCode(() -> new PeriodeModele(fixe, Optional.of(7)));

        // Assert
        assertThat(erreur).isEqualTo("periode:" + PeriodeRapport.INVALIDE);
    }

    @Test
    void doitRefuserDesJoursGlissantsHorsBornesDesLEnregistrement() {
        // Act
        String erreur = champEtCode(() -> PeriodeModele.glissante(400));

        // Assert
        assertThat(erreur).isEqualTo("periode:" + PeriodeRapport.INVALIDE);
    }

    @Test
    void doitExigerLaPartieFixeDUnePeriodeDeModele() {
        // Act & Assert
        assertThatThrownBy(() -> new PeriodeModele(null, Optional.of(7))).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLaPartieGlissanteDUnePeriodeDeModele() {
        // Act & Assert
        assertThatThrownBy(() -> new PeriodeModele(Optional.empty(), null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitConserverLesValeursDUnFiltre() {
        // Arrange
        FiltresRapport filtres = new FiltresRapport(Map.of("unites", Set.of("U1", "U2")));

        // Act
        Set<String> unites = filtres.de("unites");

        // Assert
        assertThat(unites).containsExactlyInAnyOrder("U1", "U2");
    }

    @Test
    void doitRendreUnEnsembleVidePourUnFiltreAbsent() {
        // Act
        Set<String> molecules = FiltresRapport.AUCUN.de("molecules");

        // Assert
        assertThat(molecules).isEmpty();
    }

    @Test
    void doitEcarterUnFiltreSansValeur() {
        // Act
        FiltresRapport filtres = new FiltresRapport(Map.of("unites", Set.of(), "molecules", Set.of("J01CA04")));

        // Assert
        assertThat(filtres.valeurs()).containsOnlyKeys("molecules");
    }

    @Test
    void doitAdmettre200ValeursParFiltre() {
        // Act
        FiltresRapport filtres = new FiltresRapport(Map.of("unites", valeurs(200)));

        // Assert
        assertThat(filtres.de("unites")).hasSize(200);
    }

    @Test
    void doitAdmettreUneValeurDe80Caracteres() {
        // Act
        FiltresRapport filtres = new FiltresRapport(Map.of("unites", Set.of("U".repeat(80))));

        // Assert
        assertThat(filtres.de("unites")).hasSize(1);
    }

    @Test
    void doitRendreDesFiltresImmuables() {
        // Arrange
        Map<String, Set<String>> saisis = new HashMap<>(Map.of("unites", new HashSet<>(Set.of("U1"))));
        FiltresRapport filtres = new FiltresRapport(saisis);

        // Act
        saisis.get("unites").add("U2");

        // Assert
        assertThat(filtres.de("unites")).containsExactly("U1");
    }

    @Test
    void doitRefuserDesFiltresAbsents() {
        // Act
        String erreur = champEtCode(() -> new FiltresRapport(null));

        // Assert
        assertThat(erreur).isEqualTo("filtres:" + FiltresRapport.INVALIDES);
    }

    @Test
    void doitRefuser201ValeursPourUnFiltre() {
        // Act
        String erreur = champEtCode(() -> new FiltresRapport(Map.of("unites", valeurs(201))));

        // Assert
        assertThat(erreur).isEqualTo("filtres:" + FiltresRapport.INVALIDES);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  "})
    void doitRefuserUnNomDeFiltreVide(String nom) {
        // Act
        String erreur = champEtCode(() -> new FiltresRapport(Map.of(nom, Set.of("U1"))));

        // Assert
        assertThat(erreur).isEqualTo("filtres:" + FiltresRapport.INVALIDES);
    }

    @Test
    void doitRefuserUnNomDeFiltreAbsent() {
        // Arrange
        Map<String, Set<String>> saisis = new HashMap<>();
        saisis.put(null, Set.of("U1"));

        // Act
        String erreur = champEtCode(() -> new FiltresRapport(saisis));

        // Assert
        assertThat(erreur).isEqualTo("filtres:" + FiltresRapport.INVALIDES);
    }

    @Test
    void doitRefuserUnFiltreSansEnsemble() {
        // Arrange
        Map<String, Set<String>> saisis = new HashMap<>();
        saisis.put("unites", null);

        // Act
        String erreur = champEtCode(() -> new FiltresRapport(saisis));

        // Assert
        assertThat(erreur).isEqualTo("filtres:" + FiltresRapport.INVALIDES);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void doitRefuserUneValeurDeFiltreVide(String valeur) {
        // Act
        String erreur = champEtCode(() -> new FiltresRapport(Map.of("unites", Set.of(valeur))));

        // Assert
        assertThat(erreur).isEqualTo("filtres:" + FiltresRapport.INVALIDES);
    }

    @Test
    void doitRefuserUneValeurDeFiltreAbsente() {
        // Arrange
        Set<String> avecAbsente = new HashSet<>(Collections.singleton(null));

        // Act
        String erreur = champEtCode(() -> new FiltresRapport(Map.of("unites", avecAbsente)));

        // Assert
        assertThat(erreur).isEqualTo("filtres:" + FiltresRapport.INVALIDES);
    }

    @Test
    void doitRefuserUneValeurDeFiltreDe81Caracteres() {
        // Act
        String erreur = champEtCode(() -> new FiltresRapport(Map.of("unites", Set.of("U".repeat(81)))));

        // Assert
        assertThat(erreur).isEqualTo("filtres:" + FiltresRapport.INVALIDES);
    }

    @Test
    void doitConserverLesCriteresDUnRapport() {
        // Act
        CriteresRapport criteres = new CriteresRapport(TypeRapport.ALERTES, FiltresRapport.AUCUN, Optional.of("REGLE"));

        // Assert
        assertThat(criteres.regroupement()).contains("REGLE");
    }

    @Test
    void doitExigerLeTypeDesCriteres() {
        // Act & Assert
        assertThatThrownBy(() -> new CriteresRapport(null, FiltresRapport.AUCUN, Optional.empty()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLesFiltresDesCriteres() {
        // Act & Assert
        assertThatThrownBy(() -> new CriteresRapport(TypeRapport.ALERTES, null, Optional.empty()))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitExigerLeRegroupementDesCriteres() {
        // Act & Assert
        assertThatThrownBy(() -> new CriteresRapport(TypeRapport.ALERTES, FiltresRapport.AUCUN, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitAdmettreUnCodeDeModeleAuMotif() {
        // Act
        CodeModeleRapport code = new CodeModeleRapport("CONSO-ATC_90J.1");

        // Assert
        assertThat(code.valeur()).isEqualTo("CONSO-ATC_90J.1");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "conso", "-A", "A1234567890123456789012345678901234567890"})
    void doitRefuserUnCodeDeModeleMalForme(String code) {
        // Act
        String erreur = champEtCode(() -> new CodeModeleRapport(code));

        // Assert
        assertThat(erreur).isEqualTo("code:" + CodeModeleRapport.INVALIDE);
    }

    @Test
    void doitAdmettreDesLibellesFrancaisEtAnglais() {
        // Act
        LibellesRapport libelles = new LibellesRapport(Map.of("fr-CA", "Consommation", "en-CA", "Use"));

        // Assert
        assertThat(libelles.parLangue()).containsEntry("en-CA", "Use");
    }

    @Test
    void doitAdmettreUnLibelleDe120Caracteres() {
        // Act
        LibellesRapport libelles = new LibellesRapport(Map.of("fr-CA", "L".repeat(120)));

        // Assert
        assertThat(libelles.parLangue().get("fr-CA")).hasSize(120);
    }

    @Test
    void doitRefuserDesLibellesAbsents() {
        // Act
        String erreur = champEtCode(() -> new LibellesRapport(null));

        // Assert
        assertThat(erreur).isEqualTo("libelles:" + LibellesRapport.INVALIDES);
    }

    @Test
    void doitRefuserDesLibellesSansFrancais() {
        // Act
        String erreur = champEtCode(() -> new LibellesRapport(Map.of("en-CA", "Use")));

        // Assert
        assertThat(erreur).isEqualTo("libelles:" + LibellesRapport.INVALIDES);
    }

    @Test
    void doitRefuserUnLibelleFrancaisVide() {
        // Act
        String erreur = champEtCode(() -> new LibellesRapport(Map.of("fr-CA", " ")));

        // Assert
        assertThat(erreur).isEqualTo("libelles:" + LibellesRapport.INVALIDES);
    }

    @Test
    void doitRefuserUnLibelleAnglaisDe121Caracteres() {
        // Act
        String erreur = champEtCode(() -> new LibellesRapport(Map.of("fr-CA", "Conso", "en-CA", "L".repeat(121))));

        // Assert
        assertThat(erreur).isEqualTo("libelles:" + LibellesRapport.INVALIDES);
    }

    @Test
    void doitExigerLaValeurDeLIdentifiantDeModele() {
        // Act & Assert
        assertThatThrownBy(() -> new ModeleRapportId(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void doitPorterLesCodesStablesDesExceptions() {
        // Act
        Map<String, String> codes = Map.of(new ModeleRapportIntrouvable().code(), ModeleRapportIntrouvable.CODE,
                new ModeleRapportExistant().code(), ModeleRapportExistant.CODE,
                new ModelesRapportComplets().code(), ModelesRapportComplets.CODE,
                new RapportTropVolumineux().code(), RapportTropVolumineux.CODE);

        // Assert
        assertThat(codes).containsOnlyKeys("rapport.modele.introuvable", "rapport.modele.code-existant",
                "rapport.modele.limite-atteinte", "rapport.volume-depasse");
    }
}
