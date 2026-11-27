package ca.vinaitsolution.vinamedic.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.locataire.application.commande.DefinirFournisseurIdentiteCommande;
import ca.vinaitsolution.vinamedic.locataire.application.validator.FournisseurIdentiteValidator;
import ca.vinaitsolution.vinamedic.locataire.domaine.port.FournisseurIdentiteRepository;

/** Définit le fournisseur d'identité d'un tenant (MT-12 a, règles 1 et 4) ; effet à la requête suivante. */
public class DefinirFournisseurIdentiteGestionnaire {

    private final FournisseurIdentiteValidator validator;
    private final FournisseurIdentiteRepository fournisseurs;

    public DefinirFournisseurIdentiteGestionnaire(FournisseurIdentiteValidator validator, FournisseurIdentiteRepository fournisseurs) {
        this.validator = validator;
        this.fournisseurs = fournisseurs;
    }

    public void traiter(DefinirFournisseurIdentiteCommande commande) {
        fournisseurs.enregistrer(validator.valider(commande.locataire(), commande.saisie()));
    }
}
