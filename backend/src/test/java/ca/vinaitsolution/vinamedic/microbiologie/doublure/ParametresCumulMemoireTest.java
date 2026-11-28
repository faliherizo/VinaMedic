package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;

/** Contrat des paramètres de l'antibiogramme cumulé contre la doublure en mémoire. */
class ParametresCumulMemoireTest implements ParametresCumulContrat {

    private final ParametresCumulMemoire memoire = new ParametresCumulMemoire();

    @Override
    public ParametresCumulRepository parametres() {
        return memoire;
    }
}
