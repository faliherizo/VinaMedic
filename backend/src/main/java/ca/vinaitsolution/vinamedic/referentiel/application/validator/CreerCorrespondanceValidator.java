package ca.vinaitsolution.vinamedic.referentiel.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.CreerCorrespondanceCommande;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CodeSource;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.SystemeSource;

import java.util.Optional;

/**
 * Valide une demande de correspondance : champs (400), catalogue du tenant (404, CA-8), cible existante (400 sur
 * {@code valeurId}). Le domaine vérifie ensuite que la cible appartient au catalogue et qu'elle est en vigueur (CA-6).
 */
public class CreerCorrespondanceValidator {

    private final CatalogueRepository catalogues;
    private final ValeurCatalogueRepository valeurs;
    private final Horloge horloge;

    public CreerCorrespondanceValidator(CatalogueRepository catalogues, ValeurCatalogueRepository valeurs,
                                        Horloge horloge) {
        this.catalogues = catalogues;
        this.valeurs = valeurs;
        this.horloge = horloge;
    }

    public CorrespondanceValidee valider(CreerCorrespondanceCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SystemeSource> systeme = erreurs.champ(() -> new SystemeSource(commande.systemeSource()));
        Optional<CodeSource> code = erreurs.champ(() -> new CodeSource(commande.codeSource()));
        erreurs.verifier();
        catalogues.charger(commande.locataire(), commande.catalogue()).orElseThrow(CatalogueIntrouvable::new);
        ValeurCatalogue cible = valeurs.charger(commande.locataire(), commande.valeur())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
        return new CorrespondanceValidee(cible, new Correspondance.Origine(systeme.orElseThrow(), code.orElseThrow()),
                commande.effetDu().orElseGet(horloge::aujourdhui));
    }
}
