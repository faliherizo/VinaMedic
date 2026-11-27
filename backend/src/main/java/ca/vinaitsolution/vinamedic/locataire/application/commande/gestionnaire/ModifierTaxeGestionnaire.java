package ca.vinaitsolution.vinamedic.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.locataire.application.commande.ModifierTaxeCommande;
import ca.vinaitsolution.vinamedic.locataire.application.validator.TaxeValidator;
import ca.vinaitsolution.vinamedic.locataire.domaine.entite.Taxe;
import ca.vinaitsolution.vinamedic.locataire.domaine.exception.TaxeIntrouvable;
import ca.vinaitsolution.vinamedic.locataire.domaine.port.TaxeRepository;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.DefinitionTaxe;

/** Modifie une taxe ; les préfactures déjà validées gardent le taux qu'elles portent. */
public class ModifierTaxeGestionnaire {

    private final TaxeValidator validator;
    private final TaxeRepository taxes;

    public ModifierTaxeGestionnaire(TaxeValidator validator, TaxeRepository taxes) {
        this.validator = validator;
        this.taxes = taxes;
    }

    public void traiter(ModifierTaxeCommande commande) {
        DefinitionTaxe definition = validator.valider(commande.contenu());
        Taxe taxe = taxes.charger(commande.taxe()).orElseThrow(TaxeIntrouvable::new);
        taxe.modifier(definition);
        taxes.mettreAJour(taxe);
    }
}
