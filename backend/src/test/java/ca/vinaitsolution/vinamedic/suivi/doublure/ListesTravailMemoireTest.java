package ca.vinaitsolution.vinamedic.suivi.doublure;

import ca.vinaitsolution.vinamedic.suivi.application.port.ListeTravailLecture;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.ListeTravailRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;

/** Contrat des dépôts du module suivi contre la doublure en mémoire. */
class ListesTravailMemoireTest implements DepotsSuiviContrat {

    private final ListesTravailMemoire memoire = new ListesTravailMemoire();

    @Override
    public ListeTravailRepository listes() {
        return memoire;
    }

    @Override
    public ListeTravailLecture lecture() {
        return memoire;
    }

    @Override
    public EntreeListeRepository entrees() {
        return memoire;
    }

    @Override
    public SuiviUsagerRepository suivis() {
        return memoire;
    }
}
