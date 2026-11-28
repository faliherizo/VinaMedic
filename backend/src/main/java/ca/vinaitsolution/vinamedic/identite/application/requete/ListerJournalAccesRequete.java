package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Journal des accès du tenant, du plus récent au plus ancien, paginé. */
public record ListerJournalAccesRequete(LocataireId locataire, Pagination pagination) {
}
