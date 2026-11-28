package ca.vinaitsolution.vinamedic.decision.infrastructure;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

/** Gestionnaire de transactions sans base, pour les essais hors PostgreSQL : chaque transaction réussit. */
final class TransactionsSimulees implements PlatformTransactionManager {

    @Override
    public TransactionStatus getTransaction(TransactionDefinition definition) {
        return new SimpleTransactionStatus();
    }

    @Override
    public void commit(TransactionStatus status) {
        // Aucune base : rien à valider.
    }

    @Override
    public void rollback(TransactionStatus status) {
        // Aucune base : rien à annuler.
    }
}
