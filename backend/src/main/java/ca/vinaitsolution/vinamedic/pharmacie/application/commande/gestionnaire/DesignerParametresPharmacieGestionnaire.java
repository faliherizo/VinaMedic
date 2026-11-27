package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DesignerParametresPharmacieCommande;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;

import java.util.Optional;
import java.util.UUID;

/**
 * Le tenant désigne les catalogues de voies et d'unités de la pharmacie (VM-01, ADR 0041), sur la version lue seulement (ADR 0040) ;
 * rend la nouvelle version. Journalisé (MT-05).
 */
public class DesignerParametresPharmacieGestionnaire {

    static final String CATALOGUE_INCONNU = "pharmacie.parametres.catalogue-inconnu";

    private final ParametresPharmacieRepository parametres;
    private final ValeursCatalogue catalogues;
    private final Horloge horloge;

    public DesignerParametresPharmacieGestionnaire(ParametresPharmacieRepository parametres, ValeursCatalogue catalogues,
                                                   Horloge horloge) {
        this.parametres = parametres;
        this.catalogues = catalogues;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "pharmacie.parametres.designer")
    public VersionAgregat traiter(DesignerParametresPharmacieCommande commande) {
        LocataireId locataire = commande.locataire();
        ErreursValidation erreurs = new ErreursValidation();
        verifierConnu(locataire, commande.catalogueVoies()).ifPresent(code -> erreurs.ajouter("catalogueVoiesId", code));
        verifierConnu(locataire, commande.catalogueUnites()).ifPresent(code -> erreurs.ajouter("catalogueUnitesId", code));
        erreurs.verifier();
        ParametresPharmacie courants = parametres.charger(locataire);
        courants.designer(new ParametresPharmacie.Designation(commande.catalogueVoies().map(CatalogueRef::new),
                commande.catalogueUnites().map(CatalogueRef::new)),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return courants.revision().version();
    }

    private Optional<String> verifierConnu(LocataireId locataire, Optional<UUID> catalogue) {
        return catalogue.filter(id -> catalogues.catalogue(locataire, id.toString()).isEmpty()).map(id -> CATALOGUE_INCONNU);
    }
}
