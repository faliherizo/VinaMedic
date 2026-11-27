package ca.vinaitsolution.vinamedic.laboratoire.infrastructure;

import ca.vinaitsolution.vinamedic.laboratoire.application.port.LaboratoireLecture;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ParametresLaboratoireRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.doublure.LaboratoireRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du laboratoire contre Spring Data JPA / Hibernate et PostgreSQL réel (ADR 0009). */
class LaboratoireAdaptateursTest extends IntegrationPostgres implements LaboratoireRepositoryContrat {

    @Autowired
    private ResultatRepository resultats;

    @Autowired
    private ParametresLaboratoireRepository parametres;

    @Autowired
    private LaboratoireLecture lecture;

    @Override
    public ResultatRepository resultats() {
        return resultats;
    }

    @Override
    public ParametresLaboratoireRepository parametres() {
        return parametres;
    }

    @Override
    public LaboratoireLecture lecture() {
        return lecture;
    }
}
