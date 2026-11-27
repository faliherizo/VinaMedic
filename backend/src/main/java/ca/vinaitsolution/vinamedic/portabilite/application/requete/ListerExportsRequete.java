package ca.vinaitsolution.vinamedic.portabilite.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerExportsRequete(LocataireId locataire, Pagination pagination) {
}
