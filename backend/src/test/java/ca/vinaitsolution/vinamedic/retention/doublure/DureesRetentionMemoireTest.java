package ca.vinaitsolution.vinamedic.retention.doublure;

import ca.vinaitsolution.vinamedic.retention.domaine.port.DureesRetentionRepository;

/** Le contrat exécuté contre la doublure en mémoire. */
class DureesRetentionMemoireTest implements DureesRetentionRepositoryContrat {

    private final DureesRetentionMemoire memoire = new DureesRetentionMemoire();

    @Override
    public DureesRetentionRepository politiques() {
        return memoire;
    }
}
