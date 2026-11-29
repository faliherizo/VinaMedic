package ca.vinaitsolution.vinamedic.suivi.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.application.critere.CriteresListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;

/** Export de tous les usagers composés d'une liste (EF-17), mêmes tri et filtre que la page, au format demandé. */
public record ExporterListeTravailRequete(LocataireId locataire, ListeTravailId liste, CriteresListeTravail criteres,
                                          String format) {
}
