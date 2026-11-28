package ca.vinaitsolution.vinamedic.microbiologie.api;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.FiltresCumulDemande;
import ca.vinaitsolution.vinamedic.microbiologie.api.traducteur.FiltresCumulTraducteur;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Paramètres de requête textuels de l'antibiogramme cumulé → filtres typés, paramètre fautif nommé (VM-14, § 3). */
class FiltresCumulTraducteurTest {

    @Test
    void doitLireLesDatesEtLesIdentifiantsEnIgnorantLesValeursVides() {
        // Arrange
        UUID unite = UUID.randomUUID();
        FiltresCumulDemande demande = new FiltresCumulDemande(" 2026-01-01 ", "2026-06-30", null, Arrays.asList(unite.toString(),
                "", null), List.of(), null, List.of(" MERO "), List.of("J01D"));

        // Act
        CriteresCumul filtres = FiltresCumulTraducteur.filtres(demande);

        // Assert
        assertThat(filtres.du()).contains(LocalDate.parse("2026-01-01"));
        assertThat(filtres.au()).contains(LocalDate.parse("2026-06-30"));
        assertThat(filtres.installations()).isEmpty();
        assertThat(filtres.unites()).containsExactly(unite);
        assertThat(filtres.antimicrobiens()).containsExactly("MERO");
        assertThat(filtres.classesAtc()).containsExactly("J01D");
    }

    @Test
    void doitLaisserAbsenteUnePeriodeNonDemandee() {
        // Act
        CriteresCumul filtres = FiltresCumulTraducteur.filtres(new FiltresCumulDemande(null, " ", null, null, null, null, null,
                null));

        // Assert
        assertThat(filtres.du()).isEmpty();
        assertThat(filtres.au()).isEmpty();
    }

    @Test
    void doitNommerChaqueParametreIllisible() {
        // Arrange
        FiltresCumulDemande demande = new FiltresCumulDemande("2026-02-30", "demain", List.of("x"), List.of(), List.of("y", "z"),
                List.of(UUID.randomUUID().toString(), "w"), List.of(), List.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresCumulTraducteur.filtres(demande))
                .satisfies(refus -> assertThat(refus.erreurs()).containsExactly(
                        new ErreurChamp("du", "commun.validation.format-invalide"),
                        new ErreurChamp("au", "commun.validation.format-invalide"),
                        new ErreurChamp("installation", "commun.validation.format-invalide"),
                        new ErreurChamp("typeSpecimen", "commun.validation.format-invalide"),
                        new ErreurChamp("organisme", "commun.validation.format-invalide")));
    }
}
