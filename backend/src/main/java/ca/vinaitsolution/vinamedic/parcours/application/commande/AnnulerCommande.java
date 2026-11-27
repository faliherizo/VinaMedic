package ca.vinaitsolution.vinamedic.parcours.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AnnulationVue;

public record AnnulerCommande(LocataireId locataire, AnnulationVue annulation) {
}
