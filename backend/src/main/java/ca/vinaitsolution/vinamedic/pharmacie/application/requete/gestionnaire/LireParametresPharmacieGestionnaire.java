package ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire.TraductionAdministrationGestionnaire;
import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.LireParametresPharmacieRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ParametresPharmacieVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;
import java.util.Optional;

/**
 * Paramètres de la pharmacie (catalogue des médicaments compris, désigné dans le référentiel pour le rôle
 * {@code pharmacie.medicament}, VM-04), catalogues du tenant et valeurs proposées des catalogues désignés (référentiels bornés, ≤ 200). */
public class LireParametresPharmacieGestionnaire {

    private final ParametresPharmacieRepository parametres;
    private final ValeursCatalogue catalogues;
    private final DesignationsCatalogues designations;

    public LireParametresPharmacieGestionnaire(ParametresPharmacieRepository parametres, ValeursCatalogue catalogues,
                                               DesignationsCatalogues designations) {
        this.parametres = parametres;
        this.catalogues = catalogues;
        this.designations = designations;
    }

    @ReferentielBorne
    public ParametresPharmacieVue traiter(LireParametresPharmacieRequete requete) {
        LocataireId locataire = requete.locataire();
        ParametresPharmacie courants = parametres.charger(locataire);
        ParametresPharmacie.Designation designation = courants.designation();
        return new ParametresPharmacieVue(designation.voies().map(CatalogueRef::valeur),
                designation.unites().map(CatalogueRef::valeur),
                designations.designe(locataire, TraductionAdministrationGestionnaire.ROLE_MEDICAMENT), catalogues.catalogues(locataire),
                new ParametresPharmacieVue.Choix(proposees(locataire, designation.voies()),
                        proposees(locataire, designation.unites())), courants.revision().version().numero());
    }

    private List<ValeurCatalogueVue> proposees(LocataireId locataire, Optional<CatalogueRef> catalogue) {
        return catalogue.map(designe -> catalogues.valeurs(locataire, designe.valeur().toString()).stream()
                .filter(ValeurCatalogueVue::estEnVigueur).toList()).orElse(List.of());
    }
}
