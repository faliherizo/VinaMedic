package ca.vinaitsolution.vinamedic.configuration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.configuration.application.vue.SaisieChampVue;

import java.util.List;
import java.util.UUID;

public record RedigerFormulaireCommande(LocataireId locataire, UUID formulaire, List<SaisieChampVue> champs, Acteur auteur) {
}
