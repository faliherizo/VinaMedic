package ca.vinaitsolution.vinamedic.retention.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerPurgesRequete(LocataireId locataire, Pagination pagination) {
}
