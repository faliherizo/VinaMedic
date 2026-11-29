package ca.vinaitsolution.vinamedic.intervention.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;

/** Interventions du tenant, filtrées et paginées. */
public record ListerInterventionsRequete(LocataireId locataire, CriteresInterventions criteres, Pagination pagination) {
}
