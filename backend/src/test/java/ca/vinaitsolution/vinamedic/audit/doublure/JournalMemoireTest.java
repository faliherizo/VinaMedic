package ca.vinaitsolution.vinamedic.audit.doublure;

import ca.vinaitsolution.vinamedic.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinamedic.audit.domaine.port.JournalConfigurationRepository;

/** Le contrat du journal exécuté contre la doublure en mémoire. */
class JournalMemoireTest implements JournalConfigurationContrat {

    private final JournalMemoire memoire = new JournalMemoire();

    @Override
    public JournalConfigurationRepository journal() {
        return memoire;
    }

    @Override
    public JournalConfigurationLecture lecture() {
        return memoire;
    }

    @Override
    public void ecrire(Runnable ecriture) {
        ecriture.run();
    }
}
