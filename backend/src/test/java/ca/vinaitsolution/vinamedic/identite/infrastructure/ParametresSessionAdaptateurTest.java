package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinamedic.identite.doublure.ParametresSessionContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des paramètres de session contre PostgreSQL réel (ADR 0009). */
class ParametresSessionAdaptateurTest extends IntegrationPostgres implements ParametresSessionContrat {

    @Autowired
    private ParametresSessionRepository parametres;

    @Override
    public ParametresSessionRepository parametres() {
        return parametres;
    }
}
