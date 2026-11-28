package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.port.AlertesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;

import java.util.function.Supplier;

/** Contrat du module decision contre les doublures en mémoire. */
class DecisionMemoireTest implements DecisionContrat {

    private final ReglesMemoire regles = new ReglesMemoire();
    private final AlertesMemoire alertes = new AlertesMemoire(regles);

    @Override
    public RegleRepository regles() {
        return regles;
    }

    @Override
    public RegleLecture lectureRegles() {
        return regles.lecture();
    }

    @Override
    public AlerteRepository alertes() {
        return alertes;
    }

    @Override
    public AlerteLecture lectureAlertes() {
        return alertes;
    }

    @Override
    public AlertesUsagers alertesUsagers() {
        return alertes;
    }

    @Override
    public <T> T enTransaction(Supplier<T> traitement) {
        return traitement.get();
    }
}
