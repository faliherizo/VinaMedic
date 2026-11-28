package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Plages réseau internes du tenant, paginées. */
public record ListerPlagesRequete(LocataireId locataire, Pagination pagination) {
}
