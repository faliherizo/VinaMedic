package ca.vinaitsolution.vinamedic.decision.application;

import ca.vinaitsolution.vinamedic.decision.application.mappeur.ChirurgiesMappeur;
import ca.vinaitsolution.vinamedic.decision.application.vue.TypeChirurgieVue;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** VM-11 : libellés des types de chirurgie par code ; un code présent deux fois garde ses premiers libellés (ordre du catalogue). */
class ChirurgiesMappeurTest {

    @Test
    void doitGarderLesPremiersLibellesDUnCodeEnDouble() {
        // Arrange
        List<TypeChirurgieVue> types = List.of(new TypeChirurgieVue("ORTHO-PTH", Map.of("fr-CA", "Hanche")),
                new TypeChirurgieVue("ORTHO-PTH", Map.of("fr-CA", "Doublon")), new TypeChirurgieVue("CESARIENNE", Map.of()));

        // Act
        Map<String, Map<String, String>> libelles = ChirurgiesMappeur.libelles(types);

        // Assert
        assertThat(libelles).containsEntry("ORTHO-PTH", Map.of("fr-CA", "Hanche")).containsEntry("CESARIENNE", Map.of())
                .hasSize(2);
    }
}
