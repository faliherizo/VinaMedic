package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.port.AlertesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.doublure.DecisionContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Contrat du module decision contre Spring Data JPA, les lectures SQL et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class DecisionAdaptateursTest extends IntegrationPostgres implements DecisionContrat {

    @Autowired
    private RegleRepository regles;

    @Autowired
    private RegleLecture lectureRegles;

    @Autowired
    private AlerteRepository alertes;

    @Autowired
    private AlerteLecture lectureAlertes;

    @Autowired
    private AlertesUsagers alertesUsagers;

    @Autowired
    private PlatformTransactionManager transactions;

    @Override
    public RegleRepository regles() {
        return regles;
    }

    @Override
    public RegleLecture lectureRegles() {
        return lectureRegles;
    }

    @Override
    public AlerteRepository alertes() {
        return alertes;
    }

    @Override
    public AlerteLecture lectureAlertes() {
        return lectureAlertes;
    }

    @Override
    public AlertesUsagers alertesUsagers() {
        return alertesUsagers;
    }

    @Override
    public <T> T enTransaction(Supplier<T> traitement) {
        return new TransactionTemplate(transactions).execute(etat -> traitement.get());
    }
}
