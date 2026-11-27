package ca.vinaitsolution.vinamedic.parcours.application;

import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionVue;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** ST-20 (ADR 0032) : le profil transmis ne paraît dans aucune trace — ni sexe, ni naissance. */
class AdmissionVueTest {

    @Test
    void doitMasquerLeProfilDansLesTraces() {
        // Arrange
        AdmissionVue.Profil profil = new AdmissionVue.Profil("CLINIBASE", Optional.of("F"), Optional.of(LocalDate.parse("1940-05-10")));

        // Act
        String trace = profil.toString();

        // Assert
        assertThat(trace).isEqualTo("Profil[***]").doesNotContain("1940");
    }
}
