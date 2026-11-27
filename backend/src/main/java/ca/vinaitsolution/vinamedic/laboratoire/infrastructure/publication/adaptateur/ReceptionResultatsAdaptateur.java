package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.RecevoirResultatCommande;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire.RecevoirResultatGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ReceptionResultats;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;
import org.springframework.stereotype.Component;

/** Implémente le port publié en déléguant au cas d'utilisation du module. */
@Component
public class ReceptionResultatsAdaptateur implements ReceptionResultats {

    private final RecevoirResultatGestionnaire reception;

    public ReceptionResultatsAdaptateur(RecevoirResultatGestionnaire reception) {
        this.reception = reception;
    }

    @Override
    public void recevoir(LocataireId locataire, ResultatRecuVue resultat) {
        reception.traiter(new RecevoirResultatCommande(locataire, resultat));
    }
}
