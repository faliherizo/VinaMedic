package ca.vinaitsolution.vinamedic.commun.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Filtre à valeurs multiples (EF-04, VM-26) : saisies vides ignorées, borne de 50, forme fermée, refus nommé par le paramètre. */
class ChampFiltreTest {

    private static final ChampFiltre CODE = new ChampFiltre("code", Pattern.compile("[A-Z]{1,5}"), "essai.code-invalide",
            "essai.trop-de-valeurs");

    @Test
    void doitIgnorerLesSaisiesVidesEtRetirerLesEspaces() {
        // Act
        Set<String> valeurs = ChampFiltre.nonVides(Set.of(" ABC ", "", "  "));

        // Assert
        assertThat(valeurs).containsExactly("ABC");
    }

    @Test
    void doitAccepterCinquanteValeursDeLaFormeAttendue() {
        // Arrange
        List<ErreurChamp> erreurs = new ArrayList<>();
        Set<String> valeurs = IntStream.range(0, 50).mapToObj(rang -> "" + (char) ('A' + rang / 26) + (char) ('A' + rang % 26))
                .collect(Collectors.toSet());

        // Act
        CODE.verifier(valeurs, erreurs);

        // Assert
        assertThat(erreurs).isEmpty();
    }

    @Test
    void doitRefuserPlusDeCinquanteValeursEtUneValeurHorsForme() {
        // Arrange
        List<ErreurChamp> erreurs = new ArrayList<>();
        Set<String> valeurs = IntStream.range(0, 51).mapToObj(rang -> "v" + rang).collect(Collectors.toSet());

        // Act
        CODE.verifier(valeurs, erreurs);

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("code", "essai.trop-de-valeurs"), new ErreurChamp("code", "essai.code-invalide"));
    }

    @Test
    void doitLireLesSaisiesEtRefuserUneSeuleFoisCellesHorsFormeOuIllisibles() {
        // Arrange
        List<ErreurChamp> erreurs = new ArrayList<>();

        // Act
        Set<Integer> lues = CODE.lire(Set.of("AB", "ABC", "abc", "X", " "), saisie -> saisie.length() > 1
                ? Optional.of(saisie.length()) : Optional.empty(), erreurs);

        // Assert
        assertThat(lues).containsExactlyInAnyOrder(2, 3);
        assertThat(erreurs).containsExactly(new ErreurChamp("code", "essai.code-invalide"));
    }

    @Test
    void doitLireSansErreurDesSaisiesToutesValides() {
        // Arrange
        List<ErreurChamp> erreurs = new ArrayList<>();

        // Act
        Set<String> lues = CODE.lire(Set.of("AB"), Optional::of, erreurs);

        // Assert
        assertThat(lues).containsExactly("AB");
        assertThat(erreurs).isEmpty();
    }
}
