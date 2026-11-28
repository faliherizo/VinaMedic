package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;

/** La personne connectée commence l'enrôlement de son second facteur. */
public record DemarrerEnrolementCommande(LocataireId locataire, SujetUtilisateur sujet) {

    public DemarrerEnrolementCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
    }
}
