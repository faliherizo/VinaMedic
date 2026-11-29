package ca.vinaitsolution.vinamedic.intervention.infrastructure;

import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.doublure.InterventionContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du module intervention contre Spring Data JPA, les lectures SQL et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class InterventionAdaptateursTest extends IntegrationPostgres implements InterventionContrat {

    @Autowired
    private InterventionRepository interventions;

    @Autowired
    private InterventionLecture lecture;

    @Override
    public InterventionRepository interventions() {
        return interventions;
    }

    @Override
    public InterventionLecture lecture() {
        return lecture;
    }
}
