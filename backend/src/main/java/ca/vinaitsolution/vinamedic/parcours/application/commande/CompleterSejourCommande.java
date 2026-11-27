package ca.vinaitsolution.vinamedic.parcours.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CompletionVue;

public record CompleterSejourCommande(LocataireId locataire, CompletionVue completion) {
}
