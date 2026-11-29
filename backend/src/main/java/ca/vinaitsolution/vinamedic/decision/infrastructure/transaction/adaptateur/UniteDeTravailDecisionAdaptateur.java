package ca.vinaitsolution.vinamedic.decision.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinamedic.decision.application.port.UniteDeTravail;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Transaction Spring : le cas chirurgical et l'inscription de l'usager à la boîte du dépistage s'y joignent (ADR 0048). */
public class UniteDeTravailDecisionAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailDecisionAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> traitement) {
        return transaction.execute(statut -> traitement.get());
    }
}
