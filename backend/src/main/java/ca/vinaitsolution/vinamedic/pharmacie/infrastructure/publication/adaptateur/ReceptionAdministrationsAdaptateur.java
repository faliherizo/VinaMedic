package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.RecevoirAdministrationCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.RecevoirAdministrationGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReceptionAdministrations;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;
import org.springframework.stereotype.Component;

/** Implémente le port publié en déléguant au cas d'utilisation du module. */
@Component
public class ReceptionAdministrationsAdaptateur implements ReceptionAdministrations {

    private final RecevoirAdministrationGestionnaire reception;

    public ReceptionAdministrationsAdaptateur(RecevoirAdministrationGestionnaire reception) {
        this.reception = reception;
    }

    @Override
    public boolean recevoir(LocataireId locataire, AdministrationRecueVue administration) {
        return reception.traiter(new RecevoirAdministrationCommande(locataire, administration));
    }
}
