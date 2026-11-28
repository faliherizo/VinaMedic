package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Plage réseau interne de l'établissement (EF-33) : saisie en CIDR, avec un libellé. Journalisée (MT-05). */
public record AjouterPlageCommande(LocataireId locataire, String plage, String libelle) {
}
