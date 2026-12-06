package ca.vinaitsolution.vinamedic.documentation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * La matrice de conformité réglementaire (EF-19, DV-2.18, VM-23) reste vraie : chaque critère de la section 2 du Devis y a sa ligne,
 * chaque scénario BDD, chaque classe de test et chaque story qu'elle cite existe.
 */
class ConformiteReglementaireDocumentationTest {

    private static final Path MATRICE = Path.of("../docs/analyse-metier/02-conformite-circulaire-2011-021-apes-2021.md");
    private static final Path SCENARIOS = Path.of("src/bdd/scenarios");
    private static final Path TESTS = Path.of("src/test/java");
    private static final Path CARNET = Path.of("../docs/stories/README.md");
    private static final Pattern LISTE_BDD = Pattern.compile("BDD ([0-9][0-9][-a-z0-9, ]*)");
    private static final Pattern SCENARIO = Pattern.compile("\\b[0-9]{2}(?:-[a-z]+)*");
    private static final Pattern CLASSE_DE_TEST = Pattern.compile("`([A-Z][A-Za-z0-9]+Test)`");
    private static final Pattern STORY = Pattern.compile("\\bVM-[0-9]{2}\\b");

    private static String matrice() throws IOException {
        return Files.readString(MATRICE);
    }

    private static Stream<String> fichiers(Path racine) throws IOException {
        try (Stream<Path> chemins = Files.walk(racine)) {
            return chemins.map(chemin -> chemin.getFileName().toString()).toList().stream();
        }
    }

    private static boolean scenarioExiste(List<String> scenarios, String reference) {
        return scenarios.stream().anyMatch(fichier -> fichier.equals(reference + ".md") || fichier.startsWith(reference + "-"));
    }

    @Test
    void doitDonnerUneLigneAChaqueCritereDeLaSection2() throws IOException {
        // Arrange
        String matrice = matrice();

        // Act
        List<String> absents = IntStream.rangeClosed(1, 28).mapToObj(rang -> "| DV-2." + rang + " |").filter(ligne -> !matrice.contains(ligne))
                .toList();

        // Assert
        assertThat(absents).isEmpty();
    }

    @Test
    void doitCiterDesScenariosBddQuiExistent() throws IOException {
        // Arrange
        List<String> scenarios = fichiers(SCENARIOS).toList();

        // Act
        List<String> references = LISTE_BDD.matcher(matrice()).results().map(liste -> liste.group(1))
                .flatMap(liste -> SCENARIO.matcher(liste).results().map(MatchResult::group)).distinct().toList();

        // Assert
        assertThat(references).isNotEmpty().allSatisfy(reference -> assertThat(scenarioExiste(scenarios, reference))
                .as("scénario %s", reference).isTrue());
    }

    @Test
    void doitCiterDesClassesDeTestQuiExistent() throws IOException {
        // Arrange
        List<String> classes = fichiers(TESTS).toList();

        // Act
        List<String> citees = CLASSE_DE_TEST.matcher(matrice()).results().map(classe -> classe.group(1) + ".java").distinct().toList();

        // Assert
        assertThat(classes).containsAll(citees);
    }

    @Test
    void doitCiterDesStoriesInscritesAuCarnet() throws IOException {
        // Arrange
        String carnet = Files.readString(CARNET);

        // Act
        List<String> stories = STORY.matcher(matrice()).results().map(MatchResult::group).distinct().toList();

        // Assert
        assertThat(stories).isNotEmpty().allSatisfy(story -> assertThat(carnet).contains("| " + story + " |"));
    }
}
