package ca.vinaitsolution.vinamedic.locataire.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.locataire.domaine.port.FournisseurIdentiteRepository;

class FournisseurIdentiteMemoireTest implements FournisseurIdentiteContrat {

    private final FournisseurIdentiteMemoire memoire = new FournisseurIdentiteMemoire();

    @Override
    public FournisseurIdentiteRepository fournisseurs() {
        return memoire;
    }

    @Override
    public LocataireId tenant() {
        return memoire.inscrire();
    }
}
