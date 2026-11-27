package ca.vinaitsolution.vinamedic.configuration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.configuration.application.vue.SaisieFormulaireVue;


public record CreerFormulaireCommande(LocataireId locataire, SaisieFormulaireVue saisie, Acteur auteur) {
}
