package ca.vinaitsolution.vinamedic.decision.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Règles de dépistage du tenant et leurs versions, paginées par code. */
public record ListerReglesRequete(LocataireId locataire, Pagination pagination) {
}
