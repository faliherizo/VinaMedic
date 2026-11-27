package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Port publié aux autres modules (ST-03) : catalogues que le tenant a désignés pour le laboratoire (UUID textuels). */
public interface CataloguesLaboratoire {

    Optional<String> catalogueOrganismes(LocataireId locataire);

    Optional<String> catalogueSpecimens(LocataireId locataire);
}
