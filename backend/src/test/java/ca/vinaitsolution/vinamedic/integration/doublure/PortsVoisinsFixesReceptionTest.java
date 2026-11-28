package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ReceptionAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.ReceptionAntibiogrammesContrat;

import java.util.UUID;

/** Contrat du port publié de réception des antibiogrammes contre la doublure des ports voisins d'integration. */
class PortsVoisinsFixesReceptionTest implements ReceptionAntibiogrammesContrat {

    private final PortsVoisinsFixes voisins = new PortsVoisinsFixes();

    @Override
    public ReceptionAntibiogrammes reception() {
        return voisins;
    }

    @Override
    public LocataireId tenant() {
        return new LocataireId(UUID.randomUUID());
    }
}
