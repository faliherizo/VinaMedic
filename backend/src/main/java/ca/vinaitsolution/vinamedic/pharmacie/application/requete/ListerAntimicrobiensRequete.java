package ca.vinaitsolution.vinamedic.pharmacie.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Une page du référentiel des antimicrobiens du tenant. */
public record ListerAntimicrobiensRequete(LocataireId locataire, Pagination pagination) {
}
