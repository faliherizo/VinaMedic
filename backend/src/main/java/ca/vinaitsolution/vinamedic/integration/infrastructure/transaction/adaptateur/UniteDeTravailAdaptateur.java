package ca.vinaitsolution.vinamedic.integration.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinamedic.integration.application.port.UniteDeTravail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Transaction Spring : toute exception non vérifiée annule l'ensemble ; les adaptateurs appelés s'y joignent. Toujours une
 * transaction <em>propre</em> (REQUIRES_NEW) : appelée sous une transaction englobante — le journal de configuration d'un rejeu
 * (VM-04) —, le refus d'un message n'annule que son traitement, pas la trace ni l'entrée du journal qui le consignent.
 */
@Component
public class UniteDeTravailAdaptateur implements UniteDeTravail {

    private final TransactionTemplate transaction;

    public UniteDeTravailAdaptateur(PlatformTransactionManager transactions) {
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Override
    public <T> T executer(Supplier<T> traitement) {
        return transaction.execute(statut -> traitement.get());
    }
}
