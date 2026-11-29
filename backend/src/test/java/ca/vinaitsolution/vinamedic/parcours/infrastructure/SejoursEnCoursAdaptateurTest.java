package ca.vinaitsolution.vinamedic.parcours.infrastructure;

import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.doublure.SejoursEnCoursContrat;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du port publié des séjours en cours contre l'adaptateur SQL et PostgreSQL réel (RLS forcée). */
class SejoursEnCoursAdaptateurTest extends IntegrationPostgres implements SejoursEnCoursContrat {

    @Autowired
    private SejourRepository sejours;

    @Autowired
    private SejoursEnCours port;

    @Override
    public SejourRepository sejours() {
        return sejours;
    }

    @Override
    public SejoursEnCours port() {
        return port;
    }
}
