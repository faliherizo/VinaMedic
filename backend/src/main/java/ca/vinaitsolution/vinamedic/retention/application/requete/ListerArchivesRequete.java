package ca.vinaitsolution.vinamedic.retention.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Archive du tenant, éventuellement filtrée par catégorie. */
public record ListerArchivesRequete(LocataireId locataire, Optional<String> categorie, Pagination pagination) {
}
