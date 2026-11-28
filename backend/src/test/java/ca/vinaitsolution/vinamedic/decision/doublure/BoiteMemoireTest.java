package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;

/** Contrat de la boîte du dépistage contre la doublure en mémoire. */
class BoiteMemoireTest implements BoiteDepistageContrat {

    private final ReglesMemoire regles = new ReglesMemoire();
    private final AlertesMemoire alertes = new AlertesMemoire(regles);
    private final BoiteMemoire boite = new BoiteMemoire(alertes);

    @Override
    public BoiteDepistage boite() {
        return boite;
    }

    @Override
    public RegleRepository regles() {
        return regles;
    }

    @Override
    public AlerteRepository alertes() {
        return alertes;
    }
}
