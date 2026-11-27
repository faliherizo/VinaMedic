package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.publication.adaptateur.ReferentielAntimicrobiensAdaptateur;

/** Contrats de la pharmacie contre la doublure en mémoire (le port publié s'appuie alors sur elle). */
class AntimicrobiensMemoireTest implements AntimicrobienRepositoryContrat, ReferentielAntimicrobiensContrat {

    private final AntimicrobiensMemoire memoire = new AntimicrobiensMemoire();

    @Override
    public AntimicrobienRepository antimicrobiens() {
        return memoire;
    }

    @Override
    public AntimicrobienLecture lecture() {
        return memoire;
    }

    @Override
    public ReferentielAntimicrobiens referentiel() {
        return new ReferentielAntimicrobiensAdaptateur(memoire);
    }
}
