package ca.vinaitsolution.vinamedic.suivi.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.util.Optional;

/** Prise en charge du suivi d'un usager, par l'auteur pour lui-même ou pour ce destinataire (identifiant de compte, UUID textuel). */
public record PrendreEnChargeSuiviCommande(LocataireId locataire, UsagerRef usager, Optional<String> destinataire, Acteur auteur) {
}
