package ca.vinaitsolution.vinamedic.audit.application.requete;

import ca.vinaitsolution.vinamedic.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerJournalRequete(LocataireId locataire, CriteresJournal criteres, Pagination pagination) {
}
