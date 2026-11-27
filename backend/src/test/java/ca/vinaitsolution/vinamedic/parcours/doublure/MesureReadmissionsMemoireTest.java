package ca.vinaitsolution.vinamedic.parcours.doublure;

import ca.vinaitsolution.vinamedic.parcours.application.port.MesureReadmissions;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;

/** Le contrat des réadmissions exécuté contre la doublure en mémoire. */
class MesureReadmissionsMemoireTest implements MesureReadmissionsContrat {

    private final SejourRepositoryMemoire memoire = new SejourRepositoryMemoire();

    @Override
    public SejourRepository sejours() {
        return memoire;
    }

    @Override
    public MesureReadmissions mesure() {
        return new MesureReadmissionsMemoire(memoire);
    }
}
