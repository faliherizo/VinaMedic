package ca.vinaitsolution.vinamedic.decision.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.FiltresAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.util.Optional;

/** Alertes du tenant, filtrées (filtres combinés, nouvelles du jour, usager) et paginées (EF-11, EF-04). */
public record ListerAlertesRequete(LocataireId locataire, FiltresAlertes filtres, boolean nouvellesDuJour, Optional<PatientRef> patient,
                                   Pagination pagination) {
}
