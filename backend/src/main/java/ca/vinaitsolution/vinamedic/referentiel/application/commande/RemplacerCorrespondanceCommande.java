package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;

public record RemplacerCorrespondanceCommande(LocataireId locataire, CatalogueId catalogue,
                                              CorrespondanceId correspondance, ValeurCatalogueId nouvelleValeur,
                                              LocalDate date) {
}
