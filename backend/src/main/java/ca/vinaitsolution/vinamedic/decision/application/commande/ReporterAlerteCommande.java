package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;

import java.time.LocalDate;

/** Report de l'alerte à la date choisie (EF-11) : elle revient « nouvelle » ce jour-là. */
public record ReporterAlerteCommande(LocataireId locataire, AlerteId id, LocalDate jusquAu, VersionAgregat versionLue,
                                     Acteur auteur) {
}
