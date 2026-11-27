package ca.vinaitsolution.vinamedic.referentiel.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.RoleCatalogue;

import java.util.Optional;

/** Désignations de catalogues du tenant : une par rôle, remplacée ou retirée. */
public interface DesignationCatalogueRepository {

    Optional<DesignationCatalogue> charger(LocataireId locataire, RoleCatalogue role);

    void enregistrer(DesignationCatalogue designation);

    void retirer(LocataireId locataire, RoleCatalogue role);
}
