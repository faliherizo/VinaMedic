package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

import java.util.Objects;

/** Ajoute une version à la note, sur la version lue (If-Match). */
public record ModifierNoteCommande(LocataireId locataire, NoteId id, String contenu, VersionAgregat versionLue, Acteur auteur) {

    public ModifierNoteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }

    @Override
    public String toString() {
        return "ModifierNoteCommande[id=" + id + "]";
    }
}
