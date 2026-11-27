package ca.vinaitsolution.vinamedic.locataire.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.domaine.port.DestructionRepository;
import ca.vinaitsolution.vinamedic.locataire.doublure.DestructionRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import ca.vinaitsolution.vinamedic.support.Jetons;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Contrat du registre des destructions contre Spring Data JPA et PostgreSQL (portée plateforme). */
class DestructionRepositoryAdaptateurTest extends IntegrationPostgres implements DestructionRepositoryContrat {

    @Autowired
    private DestructionRepository destructions;

    @Override
    public DestructionRepository destructions() {
        return destructions;
    }

    @Override
    public LocataireId tenantInscrit() {
        UUID locataire = UUID.randomUUID();
        Jetons.inscrire(locataire);
        return new LocataireId(locataire);
    }
}
