package ca.vinaitsolution.vinamedic.microbiologie.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.PerimetreCumulTropLarge;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CaseCumulee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CompteInterpretations;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.IsolatCandidat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PeriodeAnalyse;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PourcentageSensible;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Objets valeur de l'antibiogramme cumulé (VM-14, R-6, R-8, R-9) : seuil, comptes, % S et son arrondi, case, période. */
class ValeursCumulTest {

    private static final UUID ORGANISME = UUID.randomUUID();
    private static final CodeAntimicrobien CEFTRI = new CodeAntimicrobien("CEFTRI");

    @ParameterizedTest(name = "{0}")
    @ValueSource(ints = {0, -1, 1_001})
    void doitRefuserUnSeuilHorsBornes(int valeur) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SeuilIsolats(valeur))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("seuilMinimal",
                        SeuilIsolats.INVALIDE)));
    }

    @ParameterizedTest(name = "seuil {0}, testés {1} → masqué {2}")
    @CsvSource({"30,29,true", "30,30,false", "1,0,true", "1,1,false", "1000,999,true", "1000,1000,false"})
    void doitMasquerSousLeSeuilSeulement(int seuil, int testes, boolean attendu) {
        // Act
        boolean masque = new SeuilIsolats(seuil).masque(testes);

        // Assert
        assertThat(masque).isEqualTo(attendu);
    }

    @Test
    void doitProposerLeSeuilDeLaNorme() {
        // Act
        int seuil = SeuilIsolats.DEFAUT.valeur();

        // Assert
        assertThat(seuil).isEqualTo(30);
    }

    @ParameterizedTest(name = "S={0} I={1} R={2}")
    @CsvSource({"-1,0,0", "0,-1,0", "0,0,-1"})
    void doitRefuserUnCompteNegatif(int sensibles, int intermediaires, int resistants) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CompteInterpretations(sensibles, intermediaires, resistants));
    }

    @Test
    void doitAjouterChaqueInterpretationASonCompte() {
        // Act
        CompteInterpretations compte = CompteInterpretations.AUCUN.ajouter(Interpretation.S).ajouter(Interpretation.I)
                .ajouter(Interpretation.R).ajouter(Interpretation.R).plus(new CompteInterpretations(2, 0, 0));

        // Assert
        assertThat(compte).isEqualTo(new CompteInterpretations(3, 1, 2));
        assertThat(compte.testes()).isEqualTo(6);
    }

    @ParameterizedTest(name = "S={0} I={1} R={2} → {3}")
    @CsvSource({"2,0,1,66.67", "1,6,1,12.50", "3,1,1,60.00", "3,0,0,100.00", "0,0,4,0.00", "1,0,2,33.33", "5,0,3,62.50",
            "1,0,5,16.67"})
    void doitCalculerLePourcentageAuCentiemeDemiVersLeHaut(int sensibles, int intermediaires, int resistants, String attendu) {
        // Act
        Optional<PourcentageSensible> pourcentage = PourcentageSensible.de(new CompteInterpretations(sensibles, intermediaires,
                resistants));

        // Assert
        assertThat(pourcentage).contains(new PourcentageSensible(new BigDecimal(attendu)));
    }

    @Test
    void doitArrondirLaDemieVersLeHaut() {
        // Arrange
        CompteInterpretations unSurSeizeMille = new CompteInterpretations(1, 0, 15_999);

        // Act
        Optional<PourcentageSensible> pourcentage = PourcentageSensible.de(unSurSeizeMille);

        // Assert
        assertThat(pourcentage).contains(new PourcentageSensible(new BigDecimal("0.01")));
    }

    @Test
    void doitNeRienCalculerSansIsolatTeste() {
        // Act
        Optional<PourcentageSensible> pourcentage = PourcentageSensible.de(CompteInterpretations.AUCUN);

        // Assert
        assertThat(pourcentage).isEmpty();
    }

    @Test
    void doitExigerUneValeurDePourcentage() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PourcentageSensible(null));
    }

    @Test
    void doitPublierLePourcentageDUneCaseAuSeuil() {
        // Act
        CaseCumulee cellule = CaseCumulee.calculer(ORGANISME, CEFTRI, new CompteInterpretations(3, 1, 1), new SeuilIsolats(5));

        // Assert
        assertThat(cellule.estSousSeuil()).isFalse();
        assertThat(cellule.pourcentage()).contains(new PourcentageSensible(new BigDecimal("60.00")));
        assertThat(cellule.compte().testes()).isEqualTo(5);
    }

    @Test
    void doitMasquerLePourcentageDUneCaseSousLeSeuil() {
        // Act
        CaseCumulee cellule = CaseCumulee.calculer(ORGANISME, CEFTRI, new CompteInterpretations(3, 1, 1), SeuilIsolats.DEFAUT);

        // Assert
        assertThat(cellule.estSousSeuil()).isTrue();
        assertThat(cellule.pourcentage()).isEmpty();
        assertThat(cellule.compte()).isEqualTo(new CompteInterpretations(3, 1, 1));
    }

    @Test
    void doitRefuserUneCaseSousLeSeuilQuiPublieraitUnPourcentage() {
        // Arrange
        Optional<PourcentageSensible> pourcentage = Optional.of(new PourcentageSensible(BigDecimal.TEN));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CaseCumulee(ORGANISME, CEFTRI, CompteInterpretations.AUCUN,
                pourcentage, true));
    }

    @Test
    void doitBornerLaPeriodeAuxJoursInclus() {
        // Act
        PeriodeAnalyse periode = new PeriodeAnalyse(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-06-30"));

        // Assert
        assertThat(periode.debut()).isEqualTo(LocalDateTime.parse("2026-01-01T00:00"));
        assertThat(periode.fin()).isEqualTo(LocalDateTime.parse("2026-07-01T00:00"));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"2026-03-01,2026-03-01,2026-03-02T00:00", "2021-01-01,2026-01-01,2026-01-02T00:00"})
    void doitAdmettreUnJourUniqueEtCinqAnsExactement(String du, String au, String fin) {
        // Act
        PeriodeAnalyse periode = new PeriodeAnalyse(LocalDate.parse(du), LocalDate.parse(au));

        // Assert
        assertThat(periode.fin()).isEqualTo(LocalDateTime.parse(fin));
    }

    @ParameterizedTest(name = "{0} → {1} : {2}")
    @CsvSource({"2026-03-02,2026-03-01," + PeriodeAnalyse.INVALIDE, "2021-01-01,2026-01-02," + PeriodeAnalyse.TROP_LONGUE})
    void doitRefuserUnePeriodeInverseeOuTropLongue(String du, String au, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PeriodeAnalyse(LocalDate.parse(du),
                LocalDate.parse(au))).satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("au", code)));
    }

    @Test
    void doitExigerLaPremiereBorneDeLaPeriode() {
        // Arrange
        LocalDate jour = LocalDate.parse("2026-01-01");

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PeriodeAnalyse(null, jour));
    }

    @Test
    void doitCopierLesLignesDUnCandidat() {
        // Arrange
        List<IsolatCandidat.Ligne> lignes = new ArrayList<>(List.of(new IsolatCandidat.Ligne(CEFTRI, Interpretation.S)));

        // Act
        IsolatCandidat candidat = new IsolatCandidat(UUID.randomUUID(), UUID.randomUUID(), ORGANISME,
                LocalDateTime.parse("2026-01-01T00:00"), lignes);

        // Assert
        assertThat(candidat.lignes()).isUnmodifiable().containsExactly(new IsolatCandidat.Ligne(CEFTRI, Interpretation.S));
    }

    @Test
    void doitNommerLeRefusDUnPerimetreTropLarge() {
        // Act
        PerimetreCumulTropLarge refus = new PerimetreCumulTropLarge();

        // Assert
        assertThat(refus.code()).isEqualTo("microbiologie.cumul.perimetre-trop-large");
    }
}
