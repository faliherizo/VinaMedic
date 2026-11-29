package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.decision.application.port.ResumesAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;

/** Contrat du port publié des résumés d'alertes contre la doublure en mémoire. */
class ResumesAlertesMemoireTest implements ResumesAlertesContrat {

    private final ReglesMemoire regles = new ReglesMemoire();
    private final AlertesMemoire alertes = new AlertesMemoire(regles);
    private final ResumesAlertesMemoire port = new ResumesAlertesMemoire(alertes);

    @Override
    public RegleRepository regles() {
        return regles;
    }

    @Override
    public AlerteRepository alertes() {
        return alertes;
    }

    @Override
    public ResumesAlertes port() {
        return port;
    }
}
