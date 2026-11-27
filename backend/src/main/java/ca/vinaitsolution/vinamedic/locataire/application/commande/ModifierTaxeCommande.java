package ca.vinaitsolution.vinamedic.locataire.application.commande;

import ca.vinaitsolution.vinamedic.locataire.application.commande.CreerTaxeCommande.ContenuTaxe;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.TaxeId;

/** Modification d'une taxe ; son code ne change pas. */
public record ModifierTaxeCommande(TaxeId taxe, ContenuTaxe contenu) {
}
