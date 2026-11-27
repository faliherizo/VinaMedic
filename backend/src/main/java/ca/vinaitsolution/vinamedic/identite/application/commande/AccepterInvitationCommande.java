package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeInvitation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.ReferenceExterne;

/** Acceptation d'une invitation par la personne que le fournisseur vient d'authentifier. */
public record AccepterInvitationCommande(LocataireId locataire, ReferenceExterne reference, CodeInvitation code) {
}
