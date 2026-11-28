package ca.vinaitsolution.vinamedic.consommation.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerConversionsUnitesRequete(LocataireId locataire, Pagination pagination) {
}
