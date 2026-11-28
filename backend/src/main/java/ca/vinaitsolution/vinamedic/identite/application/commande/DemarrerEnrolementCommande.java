package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.Reauthentification;

import java.util.Objects;

/** La personne connectée, depuis le réseau de l'établissement et son mot de passe ressaisi, commence l'enrôlement de son second facteur. */
public record DemarrerEnrolementCommande(LocataireId locataire, SujetUtilisateur sujet, Reauthentification preuve) {

    public DemarrerEnrolementCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(preuve, "preuve");
    }
}
