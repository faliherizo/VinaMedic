package ca.vinaitsolution.vinamedic.referentiel.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;

import java.util.Optional;

public interface CatalogueRepository {

    /** @throws ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CodeCatalogueDejaUtilise si le code est pris dans le tenant */
    void ajouter(Catalogue catalogue);

    /**
     * Remplace les libellés et la révision du catalogue si sa version enregistrée est encore {@code versionLue} ; son code n'est
     * jamais réécrit.
     *
     * @throws ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CatalogueIntrouvable si le tenant n'a pas ce catalogue
     * @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente si une autre écriture l'a précédée,
     *                                                                                    avec la révision enregistrée
     */
    void mettreAJour(Catalogue catalogue, VersionAgregat versionLue);

    Optional<Catalogue> charger(LocataireId locataire, CatalogueId id);
}
