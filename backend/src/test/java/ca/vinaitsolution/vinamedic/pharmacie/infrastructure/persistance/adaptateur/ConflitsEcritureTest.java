package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import org.hibernate.StaleObjectStateException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Reconnaissance d'une écriture concurrente (verrou optimiste, ADR 0041), quelle que soit la couche qui l'enveloppe. */
class ConflitsEcritureTest {

    static Stream<Arguments> erreurs() {
        return Stream.of(
                Arguments.of("JPA", new OptimisticLockException("version"), true),
                Arguments.of("Hibernate enveloppée", new PersistenceException(new StaleObjectStateException("Antimicrobien", 1)), true),
                Arguments.of("Spring", new ObjectOptimisticLockingFailureException("Antimicrobien", 1), true),
                Arguments.of("unicité", new DataIntegrityViolationException("doublon"), false));
    }

    @ParameterizedTest(name = "{0} : concurrente = {2}")
    @MethodSource("erreurs")
    void doitReconnaitreUneEcritureConcurrente(String cas, RuntimeException erreur, boolean attendu) {
        // Act
        boolean concurrente = AntimicrobienRepositoryAdaptateur.estConcurrente(erreur);

        // Assert
        assertThat(concurrente).isEqualTo(attendu);
    }
}
