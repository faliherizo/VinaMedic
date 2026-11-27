package ca.vinaitsolution.vinamedic.integration.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Transaction Spring : toute exception non vérifiée annule l'ensemble ; les adaptateurs appelés s'y joignent. */
@Component
public class UniteDeTravailAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> traitement) {
        return transaction.execute(statut -> traitement.get());
    }
}
