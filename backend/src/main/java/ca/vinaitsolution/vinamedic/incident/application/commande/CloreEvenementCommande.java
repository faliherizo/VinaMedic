package ca.vinaitsolution.vinamedic.incident.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.incident.application.vue.RapportVue;

import java.util.UUID;

public record CloreEvenementCommande(LocataireId locataire, UUID evenement, RapportVue rapport) {
}
