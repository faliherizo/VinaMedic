package ca.vinaitsolution.vinamedic.referentiel.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.RoleCatalogue;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/** Implémente le port publié par le dépôt des désignations. */
@Component
public class DesignationsCataloguesAdaptateur implements DesignationsCatalogues {

    private final DesignationCatalogueRepository designations;

    public DesignationsCataloguesAdaptateur(DesignationCatalogueRepository designations) {
        this.designations = designations;
    }

    @Override
    public Optional<UUID> designe(LocataireId locataire, String role) {
        return designations.charger(locataire, new RoleCatalogue(role)).map(designation -> designation.catalogue().valeur());
    }
}
