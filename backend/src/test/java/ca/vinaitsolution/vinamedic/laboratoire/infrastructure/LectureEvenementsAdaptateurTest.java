package ca.vinaitsolution.vinamedic.laboratoire.infrastructure;

import ca.vinaitsolution.vinamedic.laboratoire.application.port.LectureEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LectureEvenementsContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat de la lecture des événements positifs contre Spring Data JPA, la lecture SQL et PostgreSQL réel (RLS forcée). */
class LectureEvenementsAdaptateurTest extends IntegrationPostgres implements LectureEvenementsContrat {

    @Autowired
    private ResultatRepository resultats;

    @Autowired
    private LectureEvenements port;

    @Override
    public ResultatRepository resultats() {
        return resultats;
    }

    @Override
    public LectureEvenements port() {
        return port;
    }
}
