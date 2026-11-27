package ca.vinaitsolution.vinamedic.patient.domaine;

import ca.vinaitsolution.vinamedic.patient.domaine.valeur.DateNaissance;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.EtatCivil;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.NomPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.SexeRef;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Sexe du patient (ST-13 bis, règle 4). */
class SexeDomaineTest {

    private static final NomPatient NOM = new NomPatient("Tremblay", "Jeanne");
    private static final DateNaissance NAISSANCE = DateNaissance.au(LocalDate.parse("1985-04-12"), LocalDate.parse("2026-11-19"));

    @Test
    void doitLaisserLeSexeInconnuParDefaut() {
        // Act
        EtatCivil etatCivil = new EtatCivil(NOM, NAISSANCE);

        // Assert
        assertThat(etatCivil.sexe()).isEmpty();
    }

    @Test
    void doitPorterLeSexeDonne() {
        // Arrange
        SexeRef feminin = new SexeRef(UUID.randomUUID());

        // Act
        EtatCivil etatCivil = new EtatCivil(NOM, NAISSANCE, Optional.of(feminin));

        // Assert
        assertThat(etatCivil.sexe()).contains(feminin);
    }

    static Stream<ThrowingCallable> valeursIncompletes() {
        return Stream.of(() -> new EtatCivil(NOM, NAISSANCE, null), () -> new SexeRef(null));
    }

    @ParameterizedTest
    @MethodSource("valeursIncompletes")
    void doitExigerChaqueElement(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }
}
