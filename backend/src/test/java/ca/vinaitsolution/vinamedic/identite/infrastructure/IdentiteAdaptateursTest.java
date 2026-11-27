package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinamedic.identite.doublure.IdentiteRepositoryContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des accès contre les adaptateurs Spring Data JPA / Hibernate et PostgreSQL réel (ADR 0009). */
class IdentiteAdaptateursTest extends IntegrationPostgres implements IdentiteRepositoryContrat {

    @Autowired
    private RoleRepository roles;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Autowired
    private AttributionRepository attributions;

    @Override
    public RoleRepository roles() {
        return roles;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return utilisateurs;
    }

    @Override
    public AttributionRepository attributions() {
        return attributions;
    }
}
