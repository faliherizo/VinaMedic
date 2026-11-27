package ca.vinaitsolution.vinamedic.referentiel.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.ValeurCatalogueId;

import java.util.Optional;

public interface ValeurCatalogueRepository {

    /** @throws ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CodeCatalogueDejaUtilise si le code est pris dans le catalogue */
    void ajouter(ValeurCatalogue valeur);

    void mettreAJour(ValeurCatalogue valeur);

    Optional<ValeurCatalogue> charger(LocataireId locataire, ValeurCatalogueId id);
}
