package ca.vinaitsolution.vinamedic.patient;

import ca.vinaitsolution.vinamedic.patient.api.dto.IdentifiantSaisiDemande;
import ca.vinaitsolution.vinamedic.patient.api.dto.ValeurDemasqueeReponse;
import ca.vinaitsolution.vinamedic.patient.application.validator.CreationPatientValidee;
import ca.vinaitsolution.vinamedic.patient.application.vue.TypeIdentifiantPatientVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.ValeurDemasqueeVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Loi 25 et normes §3.4 : un objet qui porte une valeur d'identifiant ne la révèle jamais dans une trace ou un journal. */
class MasquageDesTracesTest {

    private static final String NAS = "046454286";

    static Stream<Arguments> porteurs() {
        TypeIdentifiantPatientVue type = new TypeIdentifiantPatientVue(new TypeIdentifiantRef(UUID.randomUUID()), false,
                3, true, true);
        return Stream.of(Arguments.of(new IdentifiantSaisiDemande("NAS", null, NAS)),
                Arguments.of(new ValeurDemasqueeReponse(NAS)), Arguments.of(new ValeurDemasqueeVue(NAS)),
                Arguments.of(new CreationPatientValidee.Identifiant(type, Optional.empty(), NAS)));
    }

    @ParameterizedTest
    @MethodSource("porteurs")
    void doitMasquerLaValeurDansLaTrace(Object porteur) {
        // Act
        String trace = porteur.toString();

        // Assert
        assertThat(trace).doesNotContain(NAS);
    }
}
