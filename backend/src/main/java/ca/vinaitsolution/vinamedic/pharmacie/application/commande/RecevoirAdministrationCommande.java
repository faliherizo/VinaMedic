package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;

/** Une administration reçue d'un système source, à verser à l'historique du tenant. */
public record RecevoirAdministrationCommande(LocataireId locataire, AdministrationRecueVue administration) {
}
