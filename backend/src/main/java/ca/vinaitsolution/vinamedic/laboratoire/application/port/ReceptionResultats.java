package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;

/**
 * Port publié aux autres modules (ST-01 bis) : remettre un résultat reçu d'un système source. Traduction, cycle des statuts et
 * versions relèvent du laboratoire ; les refus métier sont propagés (codes stables) pour que l'appelant annule le message.
 */
public interface ReceptionResultats {

    void recevoir(LocataireId locataire, ResultatRecuVue resultat);
}
