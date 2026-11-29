package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Personnes à qui un suivi peut être confié, page demandée. */
public record ListerDestinatairesRequete(LocataireId locataire, Pagination pagination) {
}
