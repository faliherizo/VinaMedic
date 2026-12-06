package ca.vinaitsolution.vinamedic.decision.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.ChampFiltre;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.FiltresAlertes;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Filtres combinés des alertes (EF-04, VM-26) : lecture des saisies, ET entre filtres, OU entre valeurs, refus champ par champ. */
class FiltresAlertesTest {

    private static final UUID UNITE = UUID.fromString("0f3c2b1a-0000-4000-8000-0000000000a1");

    @Test
    void doitLireLesSaisiesEnIgnorantLesValeursVides() {
        // Act
        FiltresAlertes filtres = FiltresAlertes.saisis(Set.of("NOUVELLE", "VUE", " "), Set.of("P1", ""), Set.of("DUREE"),
                Set.of(UNITE.toString()));

        // Assert
        assertThat(filtres).isEqualTo(new FiltresAlertes(Set.of(EtatAlerte.NOUVELLE, EtatAlerte.VUE), Set.of("P1"), Set.of("DUREE"),
                Set.of(UNITE)));
    }

    @Test
    void doitNeRienRestreindreSansFiltre() {
        // Act
        FiltresAlertes filtres = FiltresAlertes.saisis(Set.of(), Set.of(), Set.of(), Set.of());

        // Assert
        assertThat(filtres).isEqualTo(FiltresAlertes.AUCUN);
        assertThat(filtres.retient(EtatAlerte.TRAITEE, "P9", "AUTRE")).isTrue();
    }

    @Test
    void doitRetenirUneValeurDeChaqueFiltreEtRefuserUneValeurHorsDUnFiltre() {
        // Arrange
        FiltresAlertes filtres = new FiltresAlertes(Set.of(EtatAlerte.NOUVELLE, EtatAlerte.VUE), Set.of("P1", "P2"),
                Set.of("DUREE", "DOSE"), Set.of());

        // Act
        boolean retenue = filtres.retient(EtatAlerte.VUE, "P2", "DOSE");

        // Assert
        assertThat(retenue).isTrue();
        assertThat(filtres.retient(EtatAlerte.TRAITEE, "P2", "DOSE")).isFalse();
        assertThat(filtres.retient(EtatAlerte.VUE, "P3", "DOSE")).isFalse();
        assertThat(filtres.retient(EtatAlerte.VUE, "P2", "AUTRE")).isFalse();
    }

    @Test
    void doitRapporterToutesLesErreursDeSaisieEnUneFois() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresAlertes.saisis(Set.of("OUVERTE", "nouvelle"),
                        Set.of("P 1"), Set.of("duree"), Set.of("pas-un-identifiant")))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactlyInAnyOrder(new ErreurChamp("etat", "decision.alerte.filtre.etat-invalide"),
                        new ErreurChamp("unite", "decision.alerte.filtre.unite-invalide"),
                        new ErreurChamp("priorite", "decision.alerte.filtre.priorite-invalide"),
                        new ErreurChamp("regle", "decision.alerte.filtre.regle-invalide"));
    }

    @Test
    void doitRapporterUneSaisieIllisibleMemeQuandLesAutresFiltresSontValides() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresAlertes.saisis(Set.of("VUE"), Set.of(), Set.of(),
                        Set.of("illisible")))
                .extracting(ValidationEchouee::erreurs)
                .isEqualTo(List.of(new ErreurChamp("unite", "decision.alerte.filtre.unite-invalide")));
    }

    @Test
    void doitRefuserPlusDeCinquanteValeursParFiltre() {
        // Arrange
        Set<String> codes = IntStream.rangeClosed(1, 51).mapToObj(rang -> "P" + rang).collect(Collectors.toSet());
        Set<UUID> unites = IntStream.rangeClosed(1, 51).mapToObj(rang -> UUID.randomUUID()).collect(Collectors.toSet());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FiltresAlertes(Set.of(), codes,
                        codes.stream().map(code -> "R" + code).collect(Collectors.toSet()), unites))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactlyInAnyOrder(new ErreurChamp("unite", "decision.alerte.filtre.trop-de-valeurs"),
                        new ErreurChamp("priorite", "decision.alerte.filtre.trop-de-valeurs"),
                        new ErreurChamp("regle", "decision.alerte.filtre.trop-de-valeurs"));
    }

    @Test
    void doitAccepterCinquanteValeursParFiltre() {
        // Arrange
        Set<String> codes = IntStream.rangeClosed(1, 50).mapToObj(rang -> "P" + rang).collect(Collectors.toSet());

        // Act
        FiltresAlertes filtres = new FiltresAlertes(Set.of(), codes, Set.of(), Set.of());

        // Assert
        assertThat(filtres.priorites()).hasSize(ChampFiltre.VALEURS_MAXIMUM);
    }
}
