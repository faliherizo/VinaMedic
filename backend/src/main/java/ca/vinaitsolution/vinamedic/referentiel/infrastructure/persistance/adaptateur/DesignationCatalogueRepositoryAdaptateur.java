package ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.RoleCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.depot.DesignationCatalogueDepot;
import ca.vinaitsolution.vinamedic.referentiel.infrastructure.persistance.jpa.DesignationCatalogueJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Désignations de catalogues en Spring Data JPA (ADR 0009) ; {@code merge} insère ou remplace. */
@Repository
public class DesignationCatalogueRepositoryAdaptateur implements DesignationCatalogueRepository {

    private final DesignationCatalogueDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public DesignationCatalogueRepositoryAdaptateur(DesignationCatalogueDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DesignationCatalogue> charger(LocataireId locataire, RoleCatalogue role) {
        portee.appliquer(locataire);
        return depot.findById(new DesignationCatalogueJpa.Cle(locataire.valeur(), role.valeur()))
                .map(jpa -> new DesignationCatalogue(locataire, role, new CatalogueId(jpa.catalogueId())));
    }

    @Override
    @Transactional
    public void enregistrer(DesignationCatalogue designation) {
        portee.appliquer(designation.locataire());
        entites.merge(new DesignationCatalogueJpa(designation.locataire().valeur(), designation.role().valeur(),
                designation.catalogue().valeur()));
    }

    @Override
    @Transactional
    public void retirer(LocataireId locataire, RoleCatalogue role) {
        portee.appliquer(locataire);
        depot.deleteById(new DesignationCatalogueJpa.Cle(locataire.valeur(), role.valeur()));
    }
}
