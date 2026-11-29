package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ListerDestinatairesRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.vue.DestinataireVue;

/** Personnes habilitées à recevoir un suivi ({@value PorteeListes#GERER}, comptes actifs) : identifiant et nom, jamais le sujet. */
public class ListerDestinatairesGestionnaire {

    private final PersonnesHabilitees personnes;

    public ListerDestinatairesGestionnaire(PersonnesHabilitees personnes) {
        this.personnes = personnes;
    }

    public Page<DestinataireVue> traiter(ListerDestinatairesRequete requete) {
        return personnes.detenant(requete.locataire(), PorteeListes.GERER, requete.pagination())
                .convertir(personne -> new DestinataireVue(personne.id(), personne.nomAffiche()));
    }
}
