package ca.vinaitsolution.vinamedic.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.CreerValeurCatalogueCommande;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.OrdreAffichage;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.ValeurCatalogueId;

import java.util.Optional;

/** Ajoute une valeur à un catalogue du tenant (MT-04, CA-1, CA-2) ; l'unicité du code dans le catalogue est garantie par la base. */
public class CreerValeurCatalogueGestionnaire {

    private final CatalogueRepository catalogues;
    private final ValeurCatalogueRepository valeurs;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public CreerValeurCatalogueGestionnaire(CatalogueRepository catalogues, ValeurCatalogueRepository valeurs,
                                            GenerateurIdentifiant generateur, Horloge horloge) {
        this.catalogues = catalogues;
        this.valeurs = valeurs;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "referentiel.valeur.creer")
    public ValeurCatalogueId traiter(CreerValeurCatalogueCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeValeur> code = erreurs.champ(() -> new CodeValeur(commande.code()));
        Optional<Libelles> libelles = erreurs.champ(() -> new Libelles(commande.libelles()));
        Optional<OrdreAffichage> ordre = erreurs.champ(() -> new OrdreAffichage(commande.ordre()));
        erreurs.verifier();
        Catalogue catalogue = catalogues.charger(commande.locataire(), commande.catalogue())
                .orElseThrow(CatalogueIntrouvable::new);
        ValeurCatalogue valeur = catalogue.ajouterValeur(new ValeurCatalogueId(generateur.nouveau()), code.orElseThrow(),
                new ValeurCatalogue.Presentation(libelles.orElseThrow(), ordre.orElseThrow()),
                commande.effetDu().orElseGet(horloge::aujourdhui));
        valeurs.ajouter(valeur);
        return valeur.id();
    }
}
