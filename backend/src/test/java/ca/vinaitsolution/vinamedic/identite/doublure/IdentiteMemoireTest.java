package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;

class IdentiteMemoireTest implements IdentiteRepositoryContrat {

    private final IdentiteMemoire memoire = new IdentiteMemoire();

    @Override
    public RoleRepository roles() {
        return memoire;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return memoire;
    }

    @Override
    public AttributionRepository attributions() {
        return memoire;
    }
}
