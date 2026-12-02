package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ModeleNoteId;

import java.util.Objects;

/** Modifie un modèle de note sur la version lue (If-Match, ADR 0040). */
public record ModifierModeleNoteCommande(LocataireId locataire, ModeleNoteId id, CreerModeleNoteCommande.SaisieModele saisie,
                                         VersionAgregat versionLue, Acteur auteur) {

    public ModifierModeleNoteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
