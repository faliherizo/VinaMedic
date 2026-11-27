package ca.vinaitsolution.vinamedic.retention.doublure;

import ca.vinaitsolution.vinamedic.retention.application.port.PurgeLecture;
import ca.vinaitsolution.vinamedic.retention.domaine.port.RegistrePurgesRepository;

/** Le contrat exécuté contre la doublure en mémoire. */
class RegistrePurgesMemoireTest implements RegistrePurgesContrat {

    private final RegistrePurgesMemoire memoire = new RegistrePurgesMemoire();

    @Override
    public RegistrePurgesRepository registre() {
        return memoire;
    }

    @Override
    public PurgeLecture lecture() {
        return memoire;
    }
}
