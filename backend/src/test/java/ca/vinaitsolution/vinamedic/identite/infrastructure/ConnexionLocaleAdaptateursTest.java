package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinamedic.identite.doublure.ConnexionLocaleContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des ports de la connexion locale contre PostgreSQL réel, rôle applicatif soumis à la RLS (ADR 0009, ADR 0039). */
class ConnexionLocaleAdaptateursTest extends IntegrationPostgres implements ConnexionLocaleContrat {

    @Autowired
    private ParametresConnexionLocaleRepository parametres;
    @Autowired
    private CompteLocalRepository comptes;
    @Autowired
    private LienReinitialisationRepository liens;
    @Autowired
    private UtilisateurRepository utilisateurs;

    @Override
    public ParametresConnexionLocaleRepository parametres() {
        return parametres;
    }

    @Override
    public CompteLocalRepository comptes() {
        return comptes;
    }

    @Override
    public LienReinitialisationRepository liens() {
        return liens;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return utilisateurs;
    }
}
