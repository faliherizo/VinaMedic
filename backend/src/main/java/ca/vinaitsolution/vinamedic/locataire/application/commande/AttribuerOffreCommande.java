package ca.vinaitsolution.vinamedic.locataire.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.UUID;

/** Attribution d'une offre du catalogue à un tenant (MT-10 b, règle 3) ; offre absente de la demande : refusée sur le champ. */
public record AttribuerOffreCommande(LocataireId locataire, UUID offre) {
}
