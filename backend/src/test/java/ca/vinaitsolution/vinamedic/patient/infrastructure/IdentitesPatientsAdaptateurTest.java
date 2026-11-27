package ca.vinaitsolution.vinamedic.patient.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.port.IdentitesPatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.IdentiteVue;
import ca.vinaitsolution.vinamedic.patient.domaine.entite.Patient;
import ca.vinaitsolution.vinamedic.patient.domaine.port.PatientRepository;
import ca.vinaitsolution.vinamedic.patient.doublure.PatientsFabrique;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Identités remises à un export nominatif (ST-08) sur PostgreSQL réel : patients demandés du tenant seulement, aucun identifiant. */
class IdentitesPatientsAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private PatientRepository patients;

    @Autowired
    private IdentitesPatients identites;

    @Test
    void doitRendreLIdentiteDesPatientsDemandesDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Patient demande = PatientsFabrique.patient(locataire);
        patients.ajouter(demande);
        patients.ajouter(PatientsFabrique.patient(locataire));
        String id = demande.id().valeur().toString();

        // Act
        List<IdentiteVue> trouvees = identites.identites(locataire, Set.of(id, UUID.randomUUID().toString()));

        // Assert
        assertThat(trouvees).containsExactly(new IdentiteVue(demande.id().valeur(), "Tremblay", "Jeanne", LocalDate.parse("1985-04-12")));
        assertThat(identites.identites(new LocataireId(UUID.randomUUID()), Set.of(id))).isEmpty();
    }

    @Test
    void doitNeRienLireSansPatientDemande() {
        // Act
        List<IdentiteVue> trouvees = identites.identites(new LocataireId(UUID.randomUUID()), Set.of());

        // Assert
        assertThat(trouvees).isEmpty();
    }
}
