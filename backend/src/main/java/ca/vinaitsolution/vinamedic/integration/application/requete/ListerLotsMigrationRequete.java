package ca.vinaitsolution.vinamedic.integration.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Rapports des lots de migration du tenant (ST-10). */
public record ListerLotsMigrationRequete(LocataireId locataire, Pagination pagination) {
}
