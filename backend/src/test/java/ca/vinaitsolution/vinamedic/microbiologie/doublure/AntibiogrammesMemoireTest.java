package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;

/** Contrat des ports de la microbiologie contre la doublure en mémoire. */
class AntibiogrammesMemoireTest implements AntibiogrammesContrat {

    private final AntibiogrammesMemoire memoire = new AntibiogrammesMemoire();

    @Override
    public AntibiogrammeRepository antibiogrammes() {
        return memoire;
    }

    @Override
    public AntibiogrammeLecture lecture() {
        return memoire;
    }

    @Override
    public HistoriqueAntibiogrammes historique() {
        return memoire;
    }
}
