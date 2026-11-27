package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.InvitationRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinamedic.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinamedic.identite.doublure.RattachementContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Contrat des rattachements contre PostgreSQL réel (ADR 0009). */
class RattachementAdaptateursTest extends IntegrationPostgres implements RattachementContrat {

    @Autowired
    private IdentiteExterneRepository identites;

    @Autowired
    private InvitationRepository invitations;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Override
    public IdentiteExterneRepository identites() {
        return identites;
    }

    @Override
    public InvitationRepository invitations() {
        return invitations;
    }

    @Override
    public Utilisateur compte() {
        Utilisateur compte = IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "jtremblay");
        utilisateurs.ajouter(compte);
        return compte;
    }
}
