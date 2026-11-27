package ca.vinaitsolution.vinamedic.patient.application;

import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Patient transmis par un système source (ST-01) : aucune valeur d'identifiant ni donnée nominative dans une trace. */
class PatientSourceVueTest {

    @Test
    void doitMasquerLesValeursEtLaDemographieDansLaTrace() {
        // Arrange
        PatientSourceVue patient = new PatientSourceVue("Tremblay", "Jeanne", LocalDate.parse("1985-04-12"),
                List.of(new PatientSourceVue.Identifiant("NAM", Optional.empty(), "TREJ85041299")), Optional.empty());

        // Act
        String trace = patient.toString();

        // Assert
        assertThat(trace).isEqualTo("PatientSourceVue[identifiants=[Identifiant[codeType=NAM, valeur=***]]]");
    }
}
