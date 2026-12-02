package ca.vinaitsolution.vinamedic.laboratoire.doublure;

import ca.vinaitsolution.vinamedic.laboratoire.application.port.LectureEvenements;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;

/** Contrat de la lecture des événements positifs contre la doublure en mémoire. */
class LectureEvenementsMemoireTest implements LectureEvenementsContrat {

    private final LaboratoireMemoire memoire = new LaboratoireMemoire();

    @Override
    public ResultatRepository resultats() {
        return memoire;
    }

    @Override
    public LectureEvenements port() {
        return memoire;
    }
}
