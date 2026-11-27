package ca.vinaitsolution.vinamedic.retention.domaine.port;

import ca.vinaitsolution.vinamedic.retention.domaine.entite.Purge;

/** Registre des purges, en ajout seul. */
public interface RegistrePurgesRepository {

    void consigner(Purge purge);
}
