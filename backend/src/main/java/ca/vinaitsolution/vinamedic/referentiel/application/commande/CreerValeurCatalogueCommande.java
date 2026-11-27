package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

/** Nouvelle valeur ; sans date d'effet, elle est en vigueur dès aujourd'hui. */
public record CreerValeurCatalogueCommande(LocataireId locataire, CatalogueId catalogue, String code,
                                           Map<String, String> libelles, int ordre, Optional<LocalDate> effetDu) {
}
