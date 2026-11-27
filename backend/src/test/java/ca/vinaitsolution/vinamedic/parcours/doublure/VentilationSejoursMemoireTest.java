package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.parcours.application.port.VentilationSejours;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;

/** Le contrat de la ventilation des séjours exécuté contre la doublure en mémoire. */
class VentilationSejoursMemoireTest implements VentilationSejoursContrat {

    private final SejourRepositoryMemoire memoire = new SejourRepositoryMemoire();

    @Override
    public SejourRepository sejours() {
        return memoire;
    }

    @Override
    public VentilationSejours ventilation() {
        return new VentilationSejoursMemoire(memoire);
    }
}
