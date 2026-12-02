package ca.vinaitsolution.vinamedic.pharmacie.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

/** Une page du journal des reprises d'un antimicrobien (VM-01-R, CA-4). */
public record ListerReprisesRequete(LocataireId locataire, AntimicrobienId id, Pagination pagination) {
}
