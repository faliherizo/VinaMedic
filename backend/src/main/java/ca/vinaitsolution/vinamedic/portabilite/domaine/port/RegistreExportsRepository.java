package ca.vinaitsolution.vinamedic.portabilite.domaine.port;

import ca.vinaitsolution.vinamedic.portabilite.domaine.entite.DemandeExport;

/** Registre des exports complets, en ajout seul. */
public interface RegistreExportsRepository {

    void consigner(DemandeExport demande);
}
