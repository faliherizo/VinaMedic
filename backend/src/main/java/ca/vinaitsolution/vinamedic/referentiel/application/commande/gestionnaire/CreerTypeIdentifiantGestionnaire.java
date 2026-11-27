package ca.vinaitsolution.vinamedic.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.CreerTypeIdentifiantCommande;
import ca.vinaitsolution.vinamedic.referentiel.application.validator.CreerTypeIdentifiantValidator;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.TypeIdentifiant;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.TypeIdentifiantRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.TypeIdentifiantId;

/** Crée un type d'identifiant dans le tenant ; l'unicité du code est garantie par la base (index unique). */
public class CreerTypeIdentifiantGestionnaire {

    private final CreerTypeIdentifiantValidator validator;
    private final TypeIdentifiantRepository types;
    private final GenerateurIdentifiant generateur;

    public CreerTypeIdentifiantGestionnaire(CreerTypeIdentifiantValidator validator, TypeIdentifiantRepository types,
                                            GenerateurIdentifiant generateur) {
        this.validator = validator;
        this.types = types;
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "referentiel.type-identifiant.creer")
    public TypeIdentifiantId traiter(CreerTypeIdentifiantCommande commande) {
        TypeIdentifiant type = TypeIdentifiant.creer(new TypeIdentifiantId(generateur.nouveau()), commande.locataire(),
                validator.valider(commande));
        types.ajouter(type);
        return type.id();
    }
}
