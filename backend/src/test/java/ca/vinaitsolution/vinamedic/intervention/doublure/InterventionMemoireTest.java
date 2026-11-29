package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;

/** Contrat du module intervention contre la doublure en mémoire. */
class InterventionMemoireTest implements InterventionContrat {

    private final InterventionsMemoire interventions = new InterventionsMemoire();

    @Override
    public InterventionRepository interventions() {
        return interventions;
    }

    @Override
    public InterventionLecture lecture() {
        return interventions.lecture();
    }
}
