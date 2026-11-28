package ca.vinaitsolution.vinamedic.integration.infrastructure;

import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationFabrique;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat de l'intégration contre Spring Data JPA / Hibernate et PostgreSQL réel (ADR 0009). */
class IntegrationAdaptateursTest extends IntegrationPostgres implements IntegrationRepositoryContrat {

    @Autowired
    private ConnecteurRepository connecteurs;

    @Autowired
    private MessageRepository messages;

    @Autowired
    private QuarantaineRepository quarantaine;

    @Autowired
    private TransactionTemplate transaction;

    @Override
    public QuarantaineRepository quarantaine() {
        return quarantaine;
    }

    @Override
    public <T> T enTransaction(Supplier<T> traitement) {
        return transaction.execute(statut -> traitement.get());
    }

    @Test
    void doitRefuserDeReserverHorsDUneUniteDeTravail() {
        // Arrange
        Connecteur connecteur = IntegrationFabrique.connecteur(new LocataireId(UUID.randomUUID()), "GESPHARX-HT", UUID.randomUUID());
        connecteurs.ajouter(connecteur);
        MessageEntrant recu = IntegrationFabrique.message(connecteur, "HT-1", StatutMessage.RECU);

        // Act
        Throwable refus = catchThrowable(() -> messages.reserver(recu));

        // Assert
        assertThat(refus).isInstanceOf(IllegalTransactionStateException.class);
        assertThat(messages.parControle(connecteur.locataire(), connecteur.id(), "HT-1")).isEmpty();
    }

    @Override
    public ConnecteurRepository connecteurs() {
        return connecteurs;
    }

    @Override
    public MessageRepository messages() {
        return messages;
    }
}
