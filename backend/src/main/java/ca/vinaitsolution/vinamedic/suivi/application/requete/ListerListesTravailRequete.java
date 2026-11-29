package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Listes de travail visibles de l'utilisateur, page demandée. */
public record ListerListesTravailRequete(LocataireId locataire, Pagination pagination) {
}
