package ca.vinaitsolution.vinamedic.patient.domaine;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.IdentifiantPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;
import ca.vinaitsolution.vinamedic.patient.domaine.exception.IdentifiantEnDouble;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.EtatIdentite;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.doublure.PatientsFabrique;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class PatientTest {

    private static final TypeIdentifiantRef DOSSIER = new TypeIdentifiantRef(UUID.randomUUID());
    private final Patient patient = PatientsFabrique.patient(new LocataireId(UUID.randomUUID()));

    @Test
    void doitCreerUnPatientProvisoireSansIdentifiant() {
        // Act
        EtatIdentite etat = patient.etat();

        // Assert
        assertThat(etat).isEqualTo(EtatIdentite.PROVISOIRE);
        assertThat(patient.identifiants()).isEmpty();
    }

    @Test
    void doitAjouterUnIdentifiantProtege() {
        // Arrange
        var nas = PatientsFabrique.identifiant(PatientsFabrique.TYPE_NAS, "046454286");

        // Act
        patient.ajouterIdentifiant(PatientsFabrique.nouvelIdentifiant(), nas);

        // Assert
        assertThat(patient.identifiants()).extracting(IdentifiantPatient::protege).containsExactly(nas);
    }

    @Test
    void doitRefuserDeuxIdentifiantsDuMemeTypeEtDeLaMemePortee() {
        // Arrange
        patient.ajouterIdentifiant(PatientsFabrique.nouvelIdentifiant(),
                PatientsFabrique.identifiant(PatientsFabrique.TYPE_NAS, "046454286"));
        var autre = PatientsFabrique.identifiant(PatientsFabrique.TYPE_NAS, "130692544");

        // Act & Assert
        assertThatExceptionOfType(IdentifiantEnDouble.class).isThrownBy(() -> patient.ajouterIdentifiant(
                PatientsFabrique.nouvelIdentifiant(), autre));
    }

    @Test
    void doitAccepterLeMemeTypeDansDeuxInstallations() {
        // Arrange
        patient.ajouterIdentifiant(PatientsFabrique.nouvelIdentifiant(), PatientsFabrique.identifiant(DOSSIER,
                Optional.of(new InstallationRef(UUID.randomUUID())), "H123"));
        var gatineau = PatientsFabrique.identifiant(DOSSIER, Optional.of(new InstallationRef(UUID.randomUUID())),
                "G456");

        // Act
        patient.ajouterIdentifiant(PatientsFabrique.nouvelIdentifiant(), gatineau);

        // Assert
        assertThat(patient.identifiants()).hasSize(2);
    }

    @Test
    void doitProtegerSaListeDIdentifiants() {
        // Arrange
        var identifiants = patient.identifiants();

        // Act & Assert
        assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(identifiants::clear);
    }
}
