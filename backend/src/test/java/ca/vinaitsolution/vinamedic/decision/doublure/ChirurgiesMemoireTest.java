package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.decision.application.port.ActesChirurgicaux;
import ca.vinaitsolution.vinamedic.decision.application.port.ChirurgieLecture;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;

import java.time.LocalDate;

/** Contrat des cas chirurgicaux contre la doublure en mémoire. */
class ChirurgiesMemoireTest implements ProphylaxieContrat {

    private final ChirurgiesMemoire memoire = new ChirurgiesMemoire();

    @Override
    public ChirurgieRepository chirurgies() {
        return memoire;
    }

    @Override
    public ChirurgieLecture lecture() {
        return memoire;
    }

    @Override
    public ActesChirurgicaux actes() {
        return memoire;
    }

    @Override
    public LocalDate aujourdhui() {
        return DecisionFabrique.AUJOURDHUI;
    }
}
