package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ModifierNoteCommande;
import ca.vinaitsolution.vinamedic.intervention.application.service.EcrituresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.NoteEvolutive;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ContenuNote;

/** Ajoute une version à la note (EF-14) ; après signature, la note redevient un brouillon (EF-15). */
public class ModifierNoteGestionnaire {

    private final EcrituresNotes ecritures;

    public ModifierNoteGestionnaire(EcrituresNotes ecritures) {
        this.ecritures = ecritures;
    }

    public VersionAgregat traiter(ModifierNoteCommande commande) {
        NoteEvolutive note = ecritures.charger(commande.locataire(), commande.id());
        ContenuNote contenu = new ContenuNote(commande.contenu());
        note.modifier(contenu, new Modification(commande.versionLue(), commande.auteur(), ecritures.maintenant()));
        ecritures.enregistrer(note);
        return note.revision().version();
    }
}
