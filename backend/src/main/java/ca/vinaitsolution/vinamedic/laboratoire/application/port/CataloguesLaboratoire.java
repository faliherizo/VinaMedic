package ca.vinaitsolution.vinamedic.laboratoire.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Optional;

/** Port publié aux autres modules (ST-03) : catalogues que le tenant a désignés pour le laboratoire (UUID textuels). */
public interface CataloguesLaboratoire {

    Optional<String> catalogueOrganismes(LocataireId locataire);

    Optional<String> catalogueSpecimens(LocataireId locataire);

    /** Codes d'observation (OBX-3.1) qui portent un organisme pour ce tenant (VM-05) ; vide si aucun n'est désigné. */
    List<String> codesObservationOrganisme(LocataireId locataire);
}
