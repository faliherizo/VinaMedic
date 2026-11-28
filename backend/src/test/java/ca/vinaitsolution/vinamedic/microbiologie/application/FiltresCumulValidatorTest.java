package ca.vinaitsolution.vinamedic.microbiologie.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumulValides;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.validator.FiltresCumulValidator;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Filtres de l'antibiogramme cumulé (VM-14, § 3) : toutes les erreurs en une fois, chacune nommant son paramètre. */
class FiltresCumulValidatorTest {

    private static final Optional<LocalDate> DU = Optional.of(LocalDate.parse("2026-01-01"));
    private static final Optional<LocalDate> AU = Optional.of(LocalDate.parse("2026-06-30"));

    @Test
    void doitRendreLesFiltresValides() {
        // Arrange
        UUID installation = UUID.randomUUID();
        CriteresCumul filtres = new CriteresCumul(DU, AU, List.of(installation, installation), List.of(), List.of(), List.of(),
                List.of("MERO"), List.of("J01D"));

        // Act
        CriteresCumulValides critere = FiltresCumulValidator.valider(filtres);

        // Assert
        assertThat(critere.periode().du()).isEqualTo(DU.orElseThrow());
        assertThat(critere.installations()).containsExactly(installation);
        assertThat(critere.antimicrobiens()).containsExactly(new CodeAntimicrobien("MERO"));
        assertThat(critere.classesAtc()).containsExactly("J01D");
    }

    @Test
    void doitExigerLesDeuxBornesDeLaPeriode() {
        // Arrange
        CriteresCumul filtres = new CriteresCumul(Optional.empty(), Optional.empty(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresCumulValidator.valider(filtres))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp("du", "commun.validation.requis"),
                        new ErreurChamp("au", "commun.validation.requis")));
    }

    @Test
    void doitRapporterLaPeriodeInverseeEtLesCodesIllisiblesEnUneFois() {
        // Arrange
        CriteresCumul filtres = new CriteresCumul(AU, DU, List.of(), List.of(), List.of(), List.of(), List.of("mero!"),
                List.of("j01"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresCumulValidator.valider(filtres))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactlyInAnyOrder(
                        new ErreurChamp("au", "microbiologie.cumul.periode-invalide"),
                        new ErreurChamp("antimicrobien", CodeAntimicrobien.INVALIDE),
                        new ErreurChamp("classeAtc", "microbiologie.cumul.classe-atc-invalide")));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"installation", "unite", "typeSpecimen", "organisme", "antimicrobien", "classeAtc"})
    void doitBornerChaqueFiltreACinquanteValeurs(String champ) {
        // Arrange
        List<UUID> uuids = Collections.nCopies(51, UUID.randomUUID());
        List<String> codes = Collections.nCopies(51, "J01");
        CriteresCumul filtres = new CriteresCumul(DU, AU, champ.equals("installation") ? uuids : List.of(),
                champ.equals("unite") ? uuids : List.of(), champ.equals("typeSpecimen") ? uuids : List.of(),
                champ.equals("organisme") ? uuids : List.of(), champ.equals("antimicrobien") ? codes : List.of(),
                champ.equals("classeAtc") ? codes : List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresCumulValidator.valider(filtres))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(new ErreurChamp(champ,
                        "microbiologie.cumul.trop-de-valeurs")));
    }
}
