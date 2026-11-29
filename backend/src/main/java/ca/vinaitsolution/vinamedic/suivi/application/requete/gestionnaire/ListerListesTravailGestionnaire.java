package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.suivi.application.port.ListeTravailLecture;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ListerListesTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.vue.ListeTravailVue;

/** Listes visibles de l'utilisateur (CA-8) : une liste d'unité hors de sa portée d'installation n'est pas listée. */
public class ListerListesTravailGestionnaire {

    private final ListeTravailLecture lecture;
    private final PorteeListes portee;

    public ListerListesTravailGestionnaire(ListeTravailLecture lecture, PorteeListes portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<ListeTravailVue> traiter(ListerListesTravailRequete requete) {
        return lecture.lister(requete.locataire(), portee.unitesVisibles(requete.locataire()), requete.pagination());
    }
}
