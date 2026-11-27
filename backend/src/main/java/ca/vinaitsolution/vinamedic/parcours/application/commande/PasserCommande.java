package ca.vinaitsolution.vinamedic.parcours.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PassageVue;

public record PasserCommande(LocataireId locataire, PassageVue passage) {
}
