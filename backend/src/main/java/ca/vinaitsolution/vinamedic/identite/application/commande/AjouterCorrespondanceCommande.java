package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Un groupe de l'annuaire donnera ce rôle du tenant (EF-31). Journalisée (MT-05). */
public record AjouterCorrespondanceCommande(LocataireId locataire, String groupe, UUID roleId) {
}
