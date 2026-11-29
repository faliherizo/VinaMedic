package ca.vinaitsolution.vinamedic.suivi.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinamedic.suivi.application.port.UniteDeTravail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Transaction Spring (ADR 0012) : toute exception non vérifiée annule l'ensemble ; adaptateurs et journal s'y joignent. */
@Component
public class UniteDeTravailSuiviAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailSuiviAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> traitement) {
        return transaction.execute(statut -> traitement.get());
    }
}
