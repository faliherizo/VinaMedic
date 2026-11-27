package ca.vinaitsolution.vinamedic.locataire.application.commande;

import ca.vinaitsolution.vinamedic.locataire.application.commande.CreerOffreCommande.ContenuOffre;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.OffreId;

/** Modification d'une offre ; son code ne change pas (MT-10 b, règle 6). */
public record ModifierOffreCommande(OffreId offre, ContenuOffre contenu) {
}
