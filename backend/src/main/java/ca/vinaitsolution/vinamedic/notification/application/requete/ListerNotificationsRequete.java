package ca.vinaitsolution.vinamedic.notification.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerNotificationsRequete(LocataireId locataire, Pagination pagination) {
}
