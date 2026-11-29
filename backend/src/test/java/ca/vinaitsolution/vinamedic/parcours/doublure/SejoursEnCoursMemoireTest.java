package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;

/** Contrat du port publié des séjours en cours contre la doublure en mémoire. */
class SejoursEnCoursMemoireTest implements SejoursEnCoursContrat {

    private final SejourRepositoryMemoire memoire = new SejourRepositoryMemoire();
    private final SejoursEnCoursMemoire port = new SejoursEnCoursMemoire(memoire);

    @Override
    public SejourRepository sejours() {
        return memoire;
    }

    @Override
    public SejoursEnCours port() {
        return port;
    }
}
