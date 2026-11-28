package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;

/**
 * Port publié à {@code integration} (VM-04) : remettre une administration reçue d'un système source. Traduction des codes et
 * historique relèvent de la pharmacie ; les refus métier sont propagés (codes stables) pour que l'appelant mette le message en
 * quarantaine.
 */
public interface ReceptionAdministrations {

    /** {@code true} si une ligne a été ajoutée ; {@code false} pour un ajout déjà en vigueur ou une dose non administrée. */
    boolean recevoir(LocataireId locataire, AdministrationRecueVue administration);
}
