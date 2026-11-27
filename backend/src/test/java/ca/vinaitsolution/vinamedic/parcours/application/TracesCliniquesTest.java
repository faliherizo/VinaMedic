package ca.vinaitsolution.vinamedic.parcours.application;

import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ContexteCliniqueTransmis;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CompletionVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa.ContexteCliniqueJpa;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Le diagnostic, renseignement de santé, n'apparaît dans aucune trace (ST-16 a, règle 5 ; normes §3.4). */
class TracesCliniquesTest {

    private static final CompletionVue.Diagnostic DIAGNOSTIC = new CompletionVue.Diagnostic("A41.9", "Sepsis", "I10C");

    static Stream<Object> porteursDuDiagnostic() {
        return Stream.of(new ContexteCliniqueTransmis.Diagnostic("A41.9", "Sepsis", "I10C"), DIAGNOSTIC,
                new CompletionVue("i", "V-1", "CLINIBASE", new CompletionVue.Clinique(Optional.empty(), Optional.empty(), Optional.empty(),
                        Optional.of(DIAGNOSTIC))),
                new CliniqueVue.DiagnosticVue("A41.9", "Sepsis", "I10C"),
                new CliniqueVue(Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(new CliniqueVue.DiagnosticVue("A41.9", "Sepsis", "I10C"))),
                new ContexteCliniqueJpa(null, null, null, null, null, null, null, "A41.9", "Sepsis", "I10C"));
    }

    @ParameterizedTest
    @MethodSource("porteursDuDiagnostic")
    void doitTaireLeDiagnostic(Object porteur) {
        // Act
        String trace = porteur.toString();

        // Assert
        assertThat(trace).doesNotContain("A41.9", "Sepsis");
    }
}
