package ca.vinaitsolution.vinamedic.laboratoire.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;

public record RecevoirResultatCommande(LocataireId locataire, ResultatRecuVue resultat) {
}
