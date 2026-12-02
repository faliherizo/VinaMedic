package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.NoteId;

import java.util.Objects;
import java.util.Optional;

/** Signe la version courante de la note (EF-15), sur la version lue, après ré-authentification. */
public record SignerNoteCommande(LocataireId locataire, NoteId id, Preuve preuve, VersionAgregat versionLue, Acteur signataire) {

    /** Mot de passe ressaisi, méthode de la session et adresse source ; jamais dans {@code toString()}. */
    public record Preuve(String methode, String motDePasse, Optional<String> origine) {

        public Preuve {
            Objects.requireNonNull(methode, "methode");
            Objects.requireNonNull(origine, "origine");
        }

        @Override
        public String toString() {
            return "Preuve[methode=" + methode + ", motDePasse=***]";
        }
    }

    public SignerNoteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(preuve, "preuve");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(signataire, "signataire");
    }
}
