package ca.vinaitsolution.vinamedic.microbiologie.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.RecevoirAntibiogrammesGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.TraductionAntibiogrammeGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ReceptionAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammesMemoire;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.ReceptionAntibiogrammesContrat;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.VoisinsMicrobiologie;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.publication.adaptateur.ReceptionAntibiogrammesAdaptateur;
import ca.vinaitsolution.vinamedic.support.HorlogeReglable;

import java.time.Instant;
import java.util.UUID;

/** Contrat du port publié de réception contre son adaptateur (cas d'utilisation sur doublures). */
class ReceptionAntibiogrammesAdaptateurTest implements ReceptionAntibiogrammesContrat {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final VoisinsMicrobiologie voisins = new VoisinsMicrobiologie(locataire);
    private final ReceptionAntibiogrammesAdaptateur adaptateur = new ReceptionAntibiogrammesAdaptateur(
            new RecevoirAntibiogrammesGestionnaire(new AntibiogrammesMemoire(),
                    new TraductionAntibiogrammeGestionnaire(voisins, voisins, voisins, voisins),
                    new RecevoirAntibiogrammesGestionnaire.Laboratoire(voisins, voisins),
                    new RecevoirAntibiogrammesGestionnaire.Services(UUID::randomUUID, new HorlogeReglable(Instant.EPOCH),
                            evenement -> { }, voisins)));

    @Override
    public ReceptionAntibiogrammes reception() {
        return adaptateur;
    }

    @Override
    public LocataireId tenant() {
        return locataire;
    }
}
