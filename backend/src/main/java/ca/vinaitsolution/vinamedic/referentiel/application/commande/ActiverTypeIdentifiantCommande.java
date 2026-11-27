package ca.vinaitsolution.vinamedic.referentiel.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.TypeIdentifiantId;

import java.util.Optional;

public record ActiverTypeIdentifiantCommande(LocataireId locataire, TypeIdentifiantId type,
                                             Optional<String> justification) {
}
