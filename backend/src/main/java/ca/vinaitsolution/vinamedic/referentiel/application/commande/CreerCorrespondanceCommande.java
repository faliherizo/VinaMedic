package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CatalogueId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.ValeurCatalogueId;

import java.time.LocalDate;
import java.util.Optional;

/** Nouvelle correspondance ; sans date d'effet, elle s'applique dès aujourd'hui. */
public record CreerCorrespondanceCommande(LocataireId locataire, CatalogueId catalogue, String systemeSource,
                                          String codeSource, ValeurCatalogueId valeur, Optional<LocalDate> effetDu) {
}
