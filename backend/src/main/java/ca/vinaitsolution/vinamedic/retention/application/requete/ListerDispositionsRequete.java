package ca.vinaitsolution.vinamedic.retention.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Demandes de disposition du tenant. */
public record ListerDispositionsRequete(LocataireId locataire, Pagination pagination) {
}
