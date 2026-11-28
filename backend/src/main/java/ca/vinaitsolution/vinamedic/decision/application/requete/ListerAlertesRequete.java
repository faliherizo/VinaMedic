package ca.vinaitsolution.vinamedic.decision.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

import java.util.Optional;

/** Alertes du tenant, filtrées et paginées (EF-11). */
public record ListerAlertesRequete(LocataireId locataire, Optional<EtatAlerte> etat, Optional<String> priorite,
                                   boolean nouvellesDuJour, Optional<PatientRef> patient, Pagination pagination) {
}
