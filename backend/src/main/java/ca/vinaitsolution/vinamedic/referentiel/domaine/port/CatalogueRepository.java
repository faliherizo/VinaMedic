package ca.vinaitsolution.vinamedic.referentiel.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;

import java.util.Optional;

public interface CatalogueRepository {

    /** @throws ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CodeCatalogueDejaUtilise si le code est pris dans le tenant */
    void ajouter(Catalogue catalogue);

    /** Remplace les libellés du catalogue ; son code n'est jamais réécrit. */
    void mettreAJour(Catalogue catalogue);

    Optional<Catalogue> charger(LocataireId locataire, CatalogueId id);
}
