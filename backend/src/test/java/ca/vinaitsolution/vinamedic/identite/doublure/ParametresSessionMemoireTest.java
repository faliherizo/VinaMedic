package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresSessionRepository;

class ParametresSessionMemoireTest implements ParametresSessionContrat {

    private final ParametresSessionMemoire memoire = new ParametresSessionMemoire();

    @Override
    public ParametresSessionRepository parametres() {
        return memoire;
    }
}
