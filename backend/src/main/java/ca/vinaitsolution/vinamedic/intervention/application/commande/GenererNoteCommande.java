package ca.vinaitsolution.vinamedic.intervention.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;

import java.util.Objects;

/** Génère une note d'un modèle pour une intervention (EF-14) ; les libellés rendus sont ceux de la langue du rédacteur. */
public record GenererNoteCommande(LocataireId locataire, InterventionId intervention, String modele, String langue, Acteur auteur) {

    public GenererNoteCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(intervention, "intervention");
        Objects.requireNonNull(langue, "langue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
