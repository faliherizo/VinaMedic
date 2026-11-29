package ca.vinaitsolution.vinamedic.suivi.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

/** Transfert du suivi à ce destinataire (identifiant de compte, UUID textuel), sur la version lue (ADR 0040). */
public record TransfererSuiviCommande(LocataireId locataire, UsagerRef usager, String destinataire, VersionAgregat versionLue,
                                      Acteur auteur) {
}
