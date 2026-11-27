package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;

public record RetirerValeurCatalogueCommande(LocataireId locataire, CatalogueId catalogue, ValeurCatalogueId valeur,
                                             LocalDate date) {
}
