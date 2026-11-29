package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.application.critere.CriteresListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;

/** Page des usagers composés d'une liste (EF-09, EF-17), triés et filtrés. */
public record ConsulterListeTravailRequete(LocataireId locataire, ListeTravailId liste, CriteresListeTravail criteres,
                                           Pagination pagination) {
}
