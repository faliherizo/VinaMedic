package ca.vinaitsolution.vinamedic.referentiel.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;

public record LireCatalogueRequete(LocataireId locataire, CatalogueId catalogue) {
}
