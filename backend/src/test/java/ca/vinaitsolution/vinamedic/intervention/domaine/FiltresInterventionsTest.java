package ca.vinaitsolution.vinamedic.intervention.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.FiltresInterventions;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Filtres combinés des interventions (EF-04, VM-26) : valeurs multiples, période bornes incluses, refus champ par champ. */
class FiltresInterventionsTest {

    private static final LocalDate DU = LocalDate.parse("2026-11-01");
    private static final LocalDate AU = LocalDate.parse("2026-11-30");
    private static final UUID UNITE = UUID.fromString("0f3c2b1a-0000-4000-8000-0000000000a1");

    private static FiltresInterventions.Periode periode(String du, String au) {
        return new FiltresInterventions.Periode(Optional.ofNullable(du), Optional.ofNullable(au));
    }

    @Test
    void doitLireLesSaisiesEnIgnorantLesValeursVides() {
        // Act
        FiltresInterventions filtres = FiltresInterventions.saisis(Set.of("ARRET", " "), Set.of("ACCEPTEE"), Set.of(UNITE.toString()),
                periode(" 2026-11-01 ", "2026-11-30"));

        // Assert
        assertThat(filtres).isEqualTo(new FiltresInterventions(Set.of("ARRET"), Set.of("ACCEPTEE"), Set.of(UNITE), Optional.of(DU),
                Optional.of(AU)));
    }

    @Test
    void doitNeRienRestreindreSansFiltre() {
        // Act
        FiltresInterventions filtres = FiltresInterventions.saisis(Set.of(), Set.of(), Set.of(), periode(null, ""));

        // Assert
        assertThat(filtres).isEqualTo(FiltresInterventions.AUCUN);
        assertThat(filtres.retient("ARRET", Optional.empty(), DU)).isTrue();
    }

    @Test
    void doitRetenirLesBornesDeLaPeriodeEtLesValeursDeChaqueFiltre() {
        // Arrange
        FiltresInterventions filtres = new FiltresInterventions(Set.of("ARRET", "DESESCALADE"), Set.of("ACCEPTEE"), Set.of(),
                Optional.of(DU), Optional.of(AU));

        // Act
        boolean auDebut = filtres.retient("ARRET", Optional.of("ACCEPTEE"), DU);

        // Assert
        assertThat(auDebut).isTrue();
        assertThat(filtres.retient("DESESCALADE", Optional.of("ACCEPTEE"), AU)).isTrue();
        assertThat(filtres.retient("ARRET", Optional.of("ACCEPTEE"), DU.minusDays(1))).isFalse();
        assertThat(filtres.retient("ARRET", Optional.of("ACCEPTEE"), AU.plusDays(1))).isFalse();
        assertThat(filtres.retient("SUSPENSION", Optional.of("ACCEPTEE"), DU)).isFalse();
        assertThat(filtres.retient("ARRET", Optional.of("REFUSEE"), DU)).isFalse();
        assertThat(filtres.retient("ARRET", Optional.empty(), DU)).isFalse();
    }

    @Test
    void doitAccepterUnePeriodeDUnSeulJourOuOuverteDUnCote() {
        // Act
        FiltresInterventions unJour = new FiltresInterventions(Set.of(), Set.of(), Set.of(), Optional.of(DU), Optional.of(DU));

        // Assert
        assertThat(unJour.retient("ARRET", Optional.empty(), DU)).isTrue();
        assertThat(new FiltresInterventions(Set.of(), Set.of(), Set.of(), Optional.empty(), Optional.of(DU))
                .retient("ARRET", Optional.empty(), DU.minusYears(1))).isTrue();
    }

    @Test
    void doitRapporterToutesLesErreursDeSaisieEnUneFois() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresInterventions.saisis(Set.of("arret"),
                        Set.of("ACCEPTÉE"), Set.of("illisible"), periode("2026-02-30", "demain")))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactlyInAnyOrder(new ErreurChamp("unite", "intervention.filtre.unite-invalide"),
                        new ErreurChamp("du", "intervention.filtre.date-invalide"),
                        new ErreurChamp("au", "intervention.filtre.date-invalide"),
                        new ErreurChamp("type", "intervention.filtre.type-invalide"),
                        new ErreurChamp("resultat", "intervention.filtre.resultat-invalide"));
    }

    @Test
    void doitRefuserUnePeriodeInverseeSurLaDateDeFin() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresInterventions.saisis(Set.of(), Set.of(), Set.of(),
                        periode("2026-11-30", "2026-11-01")))
                .extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("au", "intervention.filtre.periode-inversee")));
    }

    @Test
    void doitRapporterUneSaisieIllisibleMemeQuandLesAutresFiltresSontValides() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresInterventions.saisis(Set.of("ARRET"), Set.of(),
                        Set.of(), periode("hier", null)))
                .extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("du", "intervention.filtre.date-invalide")));
    }

    @Test
    void doitRefuserPlusDeCinquanteValeursParFiltre() {
        // Arrange
        Set<String> codes = IntStream.rangeClosed(1, 51).mapToObj(rang -> "C" + rang).collect(Collectors.toSet());
        Set<UUID> unites = IntStream.rangeClosed(1, 51).mapToObj(rang -> UUID.randomUUID()).collect(Collectors.toSet());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FiltresInterventions(codes, codes, unites,
                        Optional.empty(), Optional.empty()))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactlyInAnyOrder(new ErreurChamp("type", "intervention.filtre.trop-de-valeurs"),
                        new ErreurChamp("resultat", "intervention.filtre.trop-de-valeurs"),
                        new ErreurChamp("unite", "intervention.filtre.trop-de-valeurs"));
    }
}
