package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.Objects;

/** Crée un modèle de note (VM-13, EF-14). */
public record CreerModeleNoteCommande(LocataireId locataire, String code, SaisieModele saisie, Acteur auteur) {

    /** Ce que le tenant saisit d'un modèle : libellés, type de document, corps, activation. */
    public record SaisieModele(Map<String, String> libelles, String typeDocument, String corps, boolean estActif) {

        @Override
        public String toString() {
            return "SaisieModele[typeDocument=" + typeDocument + "]";
        }
    }

    public CreerModeleNoteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(auteur, "auteur");
    }
}
