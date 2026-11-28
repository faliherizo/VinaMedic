package ca.vinaitsolution.vinamedic.microbiologie.domaine;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.OrganismeInconnu;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.service.ClassementObservations;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.IsolatClasse;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ObservationSource;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Reconnaissance des isolats et des sensibilités dans les OBX d'un groupe OBR (VM-05, contrat HL7 §3). */
class ClassementObservationsTest {

    private static final Set<String> ORGANISME = Set.of("11475-1");

    @Test
    void doitRattacherChaqueSensibiliteASonIsolat() {
        // Arrange
        ObservationSource sarm = organisme("1", "MRSA");
        ObservationSource ecoli = organisme("2", "ESCO");
        ObservationSource vanco = sensibilite("VAN", "1", "S");
        ObservationSource cipro = sensibilite("CIP", "2", "R");

        // Act
        List<IsolatClasse> isolats = ClassementObservations.classer(List.of(sarm, ecoli, vanco, cipro), ORGANISME);

        // Assert
        assertThat(isolats).containsExactly(new IsolatClasse(new NumeroIsolat("1"), "MRSA", List.of(vanco)),
                new IsolatClasse(new NumeroIsolat("2"), "ESCO", List.of(cipro)));
    }

    @Test
    void doitNumeroterUnIsolatSansSousIdentifiantEtRattacherUnSousIdentifiantPointe() {
        // Arrange
        ObservationSource vanco = sensibilite("VAN", "1.1", "S");

        // Act
        List<IsolatClasse> isolats = ClassementObservations.classer(List.of(organisme("", "MRSA"), vanco), ORGANISME);

        // Assert
        assertThat(isolats).containsExactly(new IsolatClasse(new NumeroIsolat("1"), "MRSA", List.of(vanco)));
    }

    @Test
    void doitIgnorerLesObservationsQuiNeSontPasDesSensibilites() {
        // Arrange
        List<ObservationSource> observations = List.of(organisme("1", "MRSA"), organisme("2", ""),
                new ObservationSource("564-5", "1", "100000", "UFC/mL", "", ""), sensibilite("VAN", "", "S"),
                sensibilite("11475-1", "1", "A"));

        // Act
        List<IsolatClasse> isolats = ClassementObservations.classer(observations, ORGANISME);

        // Assert
        assertThat(isolats).isEmpty();
    }

    @Test
    void doitNeRienClasserSansIsolat() {
        // Arrange
        List<ObservationSource> hematologie = List.of(new ObservationSource("718-7", "1", "98", "g/L", "L", ""));

        // Act
        List<IsolatClasse> isolats = ClassementObservations.classer(hematologie, ORGANISME);

        // Assert
        assertThat(isolats).isEmpty();
    }

    @Test
    void doitRefuserUneSensibiliteDUnIsolatSansOrganisme() {
        // Arrange
        List<ObservationSource> observations = List.of(organisme("1", "MRSA"), sensibilite("VAN", "3", "S"));

        // Act & Assert
        assertThatExceptionOfType(OrganismeInconnu.class).isThrownBy(() -> ClassementObservations.classer(observations, ORGANISME));
    }

    @Test
    void doitRendreVideLesChampsAbsents() {
        // Act
        ObservationSource observation = new ObservationSource(null, null, null, null, null, null);

        // Assert
        assertThat(observation).isEqualTo(new ObservationSource("", "", "", "", "", ""));
    }

    private static ObservationSource organisme(String isolat, String code) {
        return new ObservationSource("11475-1", isolat, code, "", "", "");
    }


    @Test
    void doitRefuserUneSensibiliteDansUnGroupeSansAucunIsolat() {
        // Arrange
        List<ObservationSource> observations = List.of(sensibilite("VAN", "1", "S"));

        // Act & Assert
        assertThatExceptionOfType(OrganismeInconnu.class).isThrownBy(() -> ClassementObservations.classer(observations, ORGANISME));
    }

    @Test
    void doitNeLireQueLesCategoriesSIR() {
        // Arrange
        List<ObservationSource> observations = List.of(organisme("1", "MRSA"), sensibilite("VAN", "1", "SDD"),
                sensibilite("MEM", "1", "N"), sensibilite("PTZ", "1", "I"));

        // Act
        List<IsolatClasse> isolats = ClassementObservations.classer(observations, ORGANISME);

        // Assert
        assertThat(isolats).singleElement().extracting(IsolatClasse::sensibilites).asInstanceOf(
                org.assertj.core.api.InstanceOfAssertFactories.LIST).extracting("code").containsExactly("PTZ");
    }

    @Test
    void doitRattacherLesSensibilitesDUnObrEnfantALIsolatParent() {
        // Arrange
        ObservationSource vanco = sensibilite("VAN", "", "R");

        // Act
        List<IsolatClasse> isolats = ClassementObservations.classerEnfant(List.of(vanco, sensibilite("11475-1", "", "S"),
                sensibilite("GRAM", "", "")), ORGANISME, "2", "MRSA");

        // Assert
        assertThat(isolats).containsExactly(new IsolatClasse(new NumeroIsolat("2"), "MRSA", List.of(vanco)));
    }

    @Test
    void doitNumeroterUnIsolatParentSansNumero() {
        // Act
        List<IsolatClasse> isolats = ClassementObservations.classerEnfant(List.of(sensibilite("VAN", "", "S")), ORGANISME, "",
                "MRSA");

        // Assert
        assertThat(isolats).singleElement().extracting(IsolatClasse::numero).isEqualTo(new NumeroIsolat("1"));
    }

    @Test
    void doitNeRienRattacherDUnObrEnfantSansSensibilite() {
        // Act
        List<IsolatClasse> isolats = ClassementObservations.classerEnfant(List.of(sensibilite("GRAM", "", "")), ORGANISME, "1", "");

        // Assert
        assertThat(isolats).isEmpty();
    }

    @Test
    void doitRefuserUnObrEnfantDontLeParentNeNommePasLOrganisme() {
        // Arrange
        List<ObservationSource> observations = List.of(sensibilite("VAN", "", "S"));

        // Act & Assert
        assertThatExceptionOfType(OrganismeInconnu.class).isThrownBy(() -> ClassementObservations.classerEnfant(observations,
                ORGANISME, "1", ""));
    }

    @Test
    void doitListerLesIsolatsDeclaresAvecOuSansSensibilite() {
        // Act
        Set<String> declares = ClassementObservations.isolatsDeclares(List.of(organisme("", "MRSA"), organisme("2", "VRE"),
                organisme("3", ""), sensibilite("VAN", "1", "S")), ORGANISME);

        // Assert
        assertThat(declares).containsExactlyInAnyOrder("1", "2");
    }

    private static ObservationSource sensibilite(String antibiotique, String isolat, String interpretation) {
        return new ObservationSource(antibiotique, isolat, "<=0.5", "mg/L", interpretation, "MIC");
    }
}
