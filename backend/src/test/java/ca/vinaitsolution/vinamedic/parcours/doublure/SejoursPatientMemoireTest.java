package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursPatient;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;

/** Contrat du port publié des séjours de la ligne du temps contre la doublure en mémoire. */
class SejoursPatientMemoireTest implements SejoursPatientContrat {

    private final SejourRepositoryMemoire memoire = new SejourRepositoryMemoire();

    @Override
    public SejourRepository sejours() {
        return memoire;
    }

    @Override
    public SejoursPatient port() {
        return memoire;
    }
}
