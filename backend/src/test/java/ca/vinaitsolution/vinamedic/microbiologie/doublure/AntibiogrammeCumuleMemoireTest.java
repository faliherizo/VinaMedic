package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeCumuleLecture;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;

/** Contrat de la lecture de l'antibiogramme cumulé contre la doublure (règles du domaine). */
class AntibiogrammeCumuleMemoireTest implements AntibiogrammeCumuleContrat {

    private final AntibiogrammesMemoire stockage = new AntibiogrammesMemoire();
    private final AntibiogrammeCumuleMemoire lecture = new AntibiogrammeCumuleMemoire(stockage);

    @Override
    public AntibiogrammeRepository antibiogrammes() {
        return stockage;
    }

    @Override
    public AntibiogrammeCumuleLecture lecture() {
        return lecture;
    }
}
