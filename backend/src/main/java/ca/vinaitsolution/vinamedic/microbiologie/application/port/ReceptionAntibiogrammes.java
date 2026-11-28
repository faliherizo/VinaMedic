package ca.vinaitsolution.vinamedic.microbiologie.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammesRecusVue;

/**
 * Port publié à {@code integration} (VM-05) : remettre un groupe OBR reçu, après sa remise au laboratoire, dans la même unité de
 * travail. Un groupe sans sensibilité ne fait rien ; les refus métier sont propagés (codes stables) pour que l'appelant annule le
 * message et le mette en exception.
 */
public interface ReceptionAntibiogrammes {

    void recevoir(LocataireId locataire, AntibiogrammesRecusVue recus);
}
