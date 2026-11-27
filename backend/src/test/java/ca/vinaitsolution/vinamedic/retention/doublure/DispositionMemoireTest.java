package ca.vinaitsolution.vinamedic.retention.doublure;

import ca.vinaitsolution.vinamedic.retention.application.port.DispositionLecture;
import ca.vinaitsolution.vinamedic.retention.domaine.port.DispositionRepository;

/** Le contrat des demandes de disposition exécuté contre la doublure en mémoire. */
class DispositionMemoireTest implements DispositionRepositoryContrat {

    private final DispositionMemoire memoire = new DispositionMemoire();

    @Override
    public DispositionRepository dispositions() {
        return memoire;
    }

    @Override
    public DispositionLecture lecture() {
        return memoire;
    }
}
