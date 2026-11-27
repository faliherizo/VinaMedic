package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ResoudreRattachementRequete(LocataireId locataire, IdentiteExterneVue identite) {
}
