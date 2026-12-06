package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DoseAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescripteur;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescription;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AdministrationJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.AdministrationPersistanceMappeur;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Une administration relue de sa ligne est celle qui a été écrite, médecin prescripteur compris (VM-18). */
class AdministrationPersistanceMappeurTest {

    private static Administration administration(Prescription prescription) {
        DoseAdministree dose = new DoseAdministree(new AntimicrobienId(UUID.randomUUID()), new CodeAntimicrobien("PIP-TAZO"),
                new QuantiteAdministree(new BigDecimal("4.5")), new UniteDose("G"), new VoieAdministration("IV"));
        return AdministrationFabrique.ajout(new Administration.Faits(new PatientRef(UUID.randomUUID()), Optional.empty(), dose,
                AdministrationFabrique.MATIN, prescription), new LocataireId(UUID.randomUUID()), "EXE-77");
    }

    static Stream<Prescription> prescriptions() {
        return Stream.of(Prescription.AUCUNE,
                new Prescription(Optional.of("Q8H"), Optional.of("ORD-77"), Optional.of(new Prescripteur("1234567", Optional.empty()))),
                new Prescription(Optional.of("Q8H"), Optional.of("ORD-77"), Optional.of(new Prescripteur("1234567",
                        Optional.of("Tremblay, Anne")))));
    }

    @ParameterizedTest
    @MethodSource("prescriptions")
    void doitRelireLAdministrationEcriteAvecSaPrescription(Prescription prescription) {
        // Arrange
        Administration ecrite = administration(prescription);

        // Act
        Administration relue = AdministrationPersistanceMappeur.administration(new AdministrationJpa(ecrite));

        // Assert
        assertThat(relue).isEqualTo(ecrite);
    }
}
