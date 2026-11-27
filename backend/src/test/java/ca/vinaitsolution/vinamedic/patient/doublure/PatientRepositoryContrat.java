package ca.vinaitsolution.vinamedic.patient.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;
import ca.vinaitsolution.vinamedic.patient.domaine.exception.IdentifiantDejaAttribue;
import ca.vinaitsolution.vinamedic.patient.domaine.port.PatientRepository;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat observable du port PatientRepository, exécuté contre la doublure et contre PostgreSQL. */
public interface PatientRepositoryContrat {

    PatientRepository repository();

    @Test
    default void doitRefuserUneValeurUniqueDejaAttribueeDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Patient premier = PatientsFabrique.patient(locataire);
        premier.ajouterIdentifiant(PatientsFabrique.nouvelIdentifiant(),
                PatientsFabrique.identifiant(PatientsFabrique.TYPE_NAS, "046454286"));
        repository().ajouter(premier);
        Patient second = PatientsFabrique.patient(locataire);
        second.ajouterIdentifiant(PatientsFabrique.nouvelIdentifiant(),
                PatientsFabrique.identifiant(PatientsFabrique.TYPE_NAS, "046454286"));

        // Act & Assert
        assertThatExceptionOfType(IdentifiantDejaAttribue.class).isThrownBy(() -> repository().ajouter(second));
    }

    @Test
    default void doitAccepterLaMemeValeurDansUnAutreTenant() {
        // Arrange
        Patient premier = PatientsFabrique.patient(new LocataireId(UUID.randomUUID()));
        premier.ajouterIdentifiant(PatientsFabrique.nouvelIdentifiant(),
                PatientsFabrique.identifiant(PatientsFabrique.TYPE_NAS, "046454286"));
        repository().ajouter(premier);
        Patient ailleurs = PatientsFabrique.patient(new LocataireId(UUID.randomUUID()));
        ailleurs.ajouterIdentifiant(PatientsFabrique.nouvelIdentifiant(),
                PatientsFabrique.identifiant(PatientsFabrique.TYPE_NAS, "046454286"));

        // Act
        Throwable refus = catchThrowable(() -> repository().ajouter(ailleurs));

        // Assert
        assertThat(refus).isNull();
    }
}
