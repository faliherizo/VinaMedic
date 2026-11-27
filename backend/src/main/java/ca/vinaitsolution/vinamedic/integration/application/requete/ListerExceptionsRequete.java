package ca.vinaitsolution.vinamedic.integration.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerExceptionsRequete(LocataireId locataire, Pagination pagination) {
}
