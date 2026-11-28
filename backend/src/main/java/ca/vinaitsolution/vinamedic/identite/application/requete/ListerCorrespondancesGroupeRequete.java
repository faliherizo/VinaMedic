package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Correspondances groupe → rôle du tenant, paginées. */
public record ListerCorrespondancesGroupeRequete(LocataireId locataire, Pagination pagination) {
}
