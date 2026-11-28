package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.RecevoirAntibiogrammesCommande;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire.RecevoirAntibiogrammesGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ReceptionAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;
import org.springframework.stereotype.Component;

/** Implémente le port publié en déléguant au cas d'utilisation du module. */
@Component
public class ReceptionAntibiogrammesAdaptateur implements ReceptionAntibiogrammes {

    private final RecevoirAntibiogrammesGestionnaire reception;

    public ReceptionAntibiogrammesAdaptateur(RecevoirAntibiogrammesGestionnaire reception) {
        this.reception = reception;
    }

    @Override
    public void recevoir(LocataireId locataire, AntibiogrammesRecusVue recus) {
        reception.traiter(new RecevoirAntibiogrammesCommande(locataire, recus));
    }
}
