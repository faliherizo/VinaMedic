package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.doublure.BoiteDepistageContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat de la boîte du dépistage contre l'adaptateur SQL et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class BoiteDepistageAdaptateurTest extends IntegrationPostgres implements BoiteDepistageContrat {

    @Autowired
    private BoiteDepistage boite;

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    @Override
    public BoiteDepistage boite() {
        return boite;
    }

    @Override
    public RegleRepository regles() {
        return regles;
    }

    @Override
    public AlerteRepository alertes() {
        return alertes;
    }
}
