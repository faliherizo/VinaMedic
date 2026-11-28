package ca.vinaitsolution.vinamedic.decision.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;

/** Une alerte du tenant et sa version (ETag). */
public record LireAlerteRequete(LocataireId locataire, AlerteId id) {
}
