package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.critere.CriteresJournalAcces;

/** Journal des accès du tenant, filtré (VM-21), du plus récent au plus ancien, paginé. */
public record ListerJournalAccesRequete(LocataireId locataire, CriteresJournalAcces criteres, Pagination pagination) {
}
