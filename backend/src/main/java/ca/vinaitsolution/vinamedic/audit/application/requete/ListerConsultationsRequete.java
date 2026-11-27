package ca.vinaitsolution.vinamedic.audit.application.requete;

import ca.vinaitsolution.vinamedic.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerConsultationsRequete(LocataireId locataire, CriteresConsultations criteres, Pagination pagination) {
}
