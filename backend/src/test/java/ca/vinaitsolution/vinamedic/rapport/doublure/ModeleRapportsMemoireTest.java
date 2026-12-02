package ca.vinaitsolution.vinamedic.rapport.doublure;

import ca.vinaitsolution.vinamedic.rapport.application.port.ModeleRapportLecture;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;

/** Contrat des ports des modèles de rapport contre la doublure en mémoire. */
class ModeleRapportsMemoireTest implements ModeleRapportContrat {

    private final ModeleRapportsMemoire memoire = new ModeleRapportsMemoire();

    @Override
    public ModeleRapportRepository modeles() {
        return memoire;
    }

    @Override
    public ModeleRapportLecture lecture() {
        return memoire;
    }
}
