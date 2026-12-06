package ca.vinaitsolution.vinamedic.suivi.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FiltresUsagersListe;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Filtres combinés des usagers d'une liste (EF-17, VM-26) : médecin, motif et spécialité à valeurs multiples. */
class FiltresUsagersListeTest {

    @Test
    void doitLireLesSaisiesSansEspacesEnIgnorantLesValeursVides() {
        // Act
        FiltresUsagersListe filtres = FiltresUsagersListe.saisis(Set.of(" MD-1 ", ""), Set.of("PNEU"), Set.of(" "));

        // Assert
        assertThat(filtres).isEqualTo(new FiltresUsagersListe(Set.of("MD-1"), Set.of("PNEU"), Set.of()));
    }

    @Test
    void doitToutRetenirSansFiltreMemeSansSejour() {
        // Act
        boolean retenu = FiltresUsagersListe.AUCUN.retient(Optional.empty(), Optional.empty(), Optional.empty());

        // Assert
        assertThat(retenu).isTrue();
    }

    @Test
    void doitRetenirEnOuEntreLesValeursEtEnEtEntreLesFiltres() {
        // Arrange
        FiltresUsagersListe filtres = new FiltresUsagersListe(Set.of("MD-1", "MD-2"), Set.of("PNEU"), Set.of("MED", "CARD"));

        // Act
        boolean retenu = filtres.retient(Optional.of("MD-2"), Optional.of("PNEU"), Optional.of("CARD"));

        // Assert
        assertThat(retenu).isTrue();
        assertThat(filtres.retient(Optional.of("MD-3"), Optional.of("PNEU"), Optional.of("MED"))).isFalse();
        assertThat(filtres.retient(Optional.of("MD-1"), Optional.of("IC"), Optional.of("MED"))).isFalse();
        assertThat(filtres.retient(Optional.of("MD-1"), Optional.of("PNEU"), Optional.of("CHIR"))).isFalse();
        assertThat(filtres.retient(Optional.empty(), Optional.of("PNEU"), Optional.of("MED"))).isFalse();
    }

    @Test
    void doitRefuserChaqueCodeTropLongEnNommantSonChamp() {
        // Arrange
        Set<String> trop = Set.of("X".repeat(21));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresUsagersListe.saisis(trop, trop, trop))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("medecin", "suivi.liste-travail.filtre.code-trop-long"),
                        new ErreurChamp("motif", "suivi.liste-travail.motif-trop-long"),
                        new ErreurChamp("specialite", "suivi.liste-travail.filtre.code-trop-long"));
    }

    @Test
    void doitRefuserPourSaFormeEtNonSaLongueurUnCodePortantUnCaractereDeControle() {
        // Arrange
        Set<String> illisible = Set.of("PN\nEU");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> FiltresUsagersListe.saisis(illisible, illisible, illisible))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("medecin", "suivi.liste-travail.filtre.code-invalide"),
                        new ErreurChamp("motif", "suivi.liste-travail.filtre.code-invalide"),
                        new ErreurChamp("specialite", "suivi.liste-travail.filtre.code-invalide"));
    }

    @Test
    void doitRefuserPlusDeCinquanteValeursParFiltre() {
        // Arrange
        Set<String> codes = IntStream.rangeClosed(1, 51).mapToObj(rang -> "C" + rang).collect(Collectors.toSet());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FiltresUsagersListe(Set.of(), codes, Set.of()))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("motif", "suivi.liste-travail.filtre.trop-de-valeurs"));
    }
}
