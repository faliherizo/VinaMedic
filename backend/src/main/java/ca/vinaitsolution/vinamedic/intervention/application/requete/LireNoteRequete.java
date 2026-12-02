package ca.vinaitsolution.vinamedic.intervention.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

/** Une note du tenant (détail, vérification). */
public record LireNoteRequete(LocataireId locataire, NoteId id) {
}
