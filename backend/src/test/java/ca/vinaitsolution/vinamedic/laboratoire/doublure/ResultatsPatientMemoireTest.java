package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;

/** Contrat du port publié de la ligne du temps contre la doublure en mémoire. */
class ResultatsPatientMemoireTest implements ResultatsPatientContrat {

    private final LaboratoireMemoire memoire = new LaboratoireMemoire();

    @Override
    public ResultatRepository resultats() {
        return memoire;
    }

    @Override
    public ResultatsPatient port() {
        return memoire;
    }
}
