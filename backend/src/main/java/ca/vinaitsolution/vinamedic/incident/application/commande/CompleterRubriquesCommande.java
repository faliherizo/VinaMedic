package ca.vinaitsolution.vinamedic.incident.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.incident.application.vue.RubriquesVue;

import java.util.UUID;

public record CompleterRubriquesCommande(LocataireId locataire, UUID evenement, RubriquesVue rubriques) {
}
