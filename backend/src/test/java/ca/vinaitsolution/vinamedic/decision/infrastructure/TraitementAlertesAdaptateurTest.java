package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.decision.application.port.TraitementAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.doublure.TraitementAlertesContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Contrat de {@code TraitementAlertes} contre l'adaptateur publié, Spring Data JPA et PostgreSQL réel (rôle applicatif, RLS). */
class TraitementAlertesAdaptateurTest extends IntegrationPostgres implements TraitementAlertesContrat {

    @Autowired
    private TraitementAlertes traitement;

    @Autowired
    private RegleRepository regles;

    @Autowired
    private AlerteRepository alertes;

    @Autowired
    private PlatformTransactionManager transactions;

    @Override
    public TraitementAlertes traitement() {
        return traitement;
    }

    @Override
    public RegleRepository regles() {
        return regles;
    }

    @Override
    public AlerteRepository alertes() {
        return alertes;
    }

    @Override
    public <T> T enTransaction(Supplier<T> traitement) {
        return new TransactionTemplate(transactions).execute(etat -> traitement.get());
    }
}
