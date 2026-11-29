package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.suivi.application.mappeur.ListesTravailMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.requete.LireListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;

import java.util.Optional;

/** Une liste visible de l'utilisateur ; absente, d'un autre tenant ou hors de sa portée : 404 (l'exception de la portée). */
public class LireListeTravailGestionnaire {

    private final PorteeListes portee;

    public LireListeTravailGestionnaire(PorteeListes portee) {
        this.portee = portee;
    }

    public Optional<ListeTravailVue> traiter(LireListeTravailRequete requete) {
        return Optional.of(ListesTravailMappeur.liste(portee.visible(requete.locataire(), requete.liste())));
    }
}
