package ca.vinaitsolution.vinamedic.incident.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerEvenementsSecuriteRequete(LocataireId locataire, Pagination pagination) {
}
