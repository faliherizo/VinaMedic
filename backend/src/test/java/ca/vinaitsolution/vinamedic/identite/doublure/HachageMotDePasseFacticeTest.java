package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.identite.application.port.HachageMotDePasse;

class HachageMotDePasseFacticeTest implements HachageMotDePasseContrat {

    private final HachageMotDePasseFactice hachage = new HachageMotDePasseFactice();

    @Override
    public HachageMotDePasse hachage() {
        return hachage;
    }
}
