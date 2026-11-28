package ca.vinaitsolution.vinamedic.integration.infrastructure;

import ca.vinaitsolution.vinamedic.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.MessageRepository;
import ca.vinaitsolution.vinamedic.integration.domaine.port.QuarantaineRepository;
import ca.vinaitsolution.vinamedic.integration.doublure.IntegrationRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat de l'intégration contre Spring Data JPA / Hibernate et PostgreSQL réel (ADR 0009). */
class IntegrationAdaptateursTest extends IntegrationPostgres implements IntegrationRepositoryContrat {

    @Autowired
    private ConnecteurRepository connecteurs;

    @Autowired
    private MessageRepository messages;

    @Autowired
    private QuarantaineRepository quarantaine;

    @Override
    public QuarantaineRepository quarantaine() {
        return quarantaine;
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
