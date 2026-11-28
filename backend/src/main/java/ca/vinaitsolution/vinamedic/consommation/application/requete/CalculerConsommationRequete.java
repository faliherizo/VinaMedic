package ca.vinaitsolution.vinamedic.consommation.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;

public record CalculerConsommationRequete(LocataireId locataire, CriteresConsommationVue criteres) {
}
