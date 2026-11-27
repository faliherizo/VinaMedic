package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.identite.application.port.GenerateurJetonReinitialisation;

class GenerateurJetonReinitialisationFacticeTest implements GenerateurJetonReinitialisationContrat {

    private final GenerateurJetonReinitialisationFactice generateur = new GenerateurJetonReinitialisationFactice();

    @Override
    public GenerateurJetonReinitialisation generateur() {
        return generateur;
    }
}
