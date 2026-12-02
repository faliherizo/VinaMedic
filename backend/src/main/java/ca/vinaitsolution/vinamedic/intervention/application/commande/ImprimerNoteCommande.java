package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

/** PDF d'une note (EF-16), produit pour cette personne, dans sa langue ; une divulgation consignée. */
public record ImprimerNoteCommande(LocataireId locataire, NoteId id, Acteur acteur, String langue) {
}
