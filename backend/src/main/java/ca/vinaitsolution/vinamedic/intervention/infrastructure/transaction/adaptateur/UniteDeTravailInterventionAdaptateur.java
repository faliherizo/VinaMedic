package ca.vinaitsolution.vinamedic.intervention.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinamedic.intervention.application.port.UniteDeTravail;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/** Transaction Spring (ADR 0012) : l'adaptateur de decision, celui d'intervention et l'écouteur d'audit s'y joignent. */
public class UniteDeTravailInterventionAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailInterventionAdaptateur(TransactionTemplate transaction) {
        this.transaction = transaction;
    }

    @Override
    public <T> T executer(Supplier<T> traitement) {
        return transaction.execute(statut -> traitement.get());
    }
}
