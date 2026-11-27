package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.patient.application.port.IdentitesPatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.IdentiteVue;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql.PatientLectureSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Identités des patients d'un export nominatif (ST-08), bornées. */
@Repository
public class IdentitesPatientsAdaptateur implements IdentitesPatients {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public IdentitesPatientsAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<IdentiteVue> identites(LocataireId locataire, Set<String> patients) {
        portee.appliquer(locataire);
        if (patients.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(PatientLectureSql.IDENTITES).param("locataire", locataire.valeur())
                .param("patients", patients.stream().map(UUID::fromString).limit(BORNE).toList()).param("borne", BORNE)
                .query((ligne, rang) -> new IdentiteVue(ligne.getObject("id", UUID.class), ligne.getString("nom"),
                        ligne.getString("prenom"), ligne.getObject("date_naissance", LocalDate.class))).list();
    }
}
