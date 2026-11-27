package ca.vinaitsolution.vinamedic.referentiel.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.doublure.CatalogueFabrique;
import ca.vinaitsolution.vinamedic.referentiel.doublure.DesignationsContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des désignations contre Spring Data JPA et PostgreSQL réel (RLS forcée), et port publié aux autres modules. */
class DesignationsAdaptateurTest extends IntegrationPostgres implements DesignationsContrat {

    @Autowired
    private DesignationCatalogueRepository designations;

    @Autowired
    private CatalogueRepository catalogues;

    @Autowired
    private DesignationsCatalogues publiees;

    @Override
    public DesignationCatalogueRepository designations() {
        return designations;
    }

    @Override
    public CatalogueRepository catalogues() {
        return catalogues;
    }

    @Test
    void doitPublierLeCatalogueDesigne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Catalogue catalogue = CatalogueFabrique.catalogue(locataire, "sexe");
        catalogues.ajouter(catalogue);
        designations.enregistrer(new DesignationCatalogue(locataire, SEXE, catalogue.id()));

        // Act
        Optional<UUID> designe = publiees.designe(locataire, SEXE.valeur());

        // Assert
        assertThat(designe).contains(catalogue.id().valeur());
    }
}
