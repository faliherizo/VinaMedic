package ca.vinaitsolution.vinamedic.incident.infrastructure;

import ca.vinaitsolution.vinamedic.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinamedic.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinamedic.incident.domaine.port.SeuilsDetectionRepository;
import ca.vinaitsolution.vinamedic.incident.doublure.IncidentRegistresContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des registres d'incident contre Spring Data JPA et PostgreSQL (RLS forcée). */
class IncidentAdaptateursTest extends IntegrationPostgres implements IncidentRegistresContrat {

    @Autowired
    private EvenementSecuriteRepository evenements;

    @Autowired
    private EvenementSecuriteLecture lecture;

    @Autowired
    private SeuilsDetectionRepository seuils;

    @Override
    public EvenementSecuriteRepository evenements() {
        return evenements;
    }

    @Override
    public EvenementSecuriteLecture lecture() {
        return lecture;
    }

    @Override
    public SeuilsDetectionRepository seuils() {
        return seuils;
    }
}
