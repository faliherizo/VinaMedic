package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.Reauthentification;

import java.util.Objects;

/** La personne connectée prouve de nouveau son identité avant un geste sensible (enrôlement du second facteur). */
public record ReauthentifierCommande(LocataireId locataire, SujetUtilisateur sujet, Reauthentification preuve) {

    public ReauthentifierCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(preuve, "preuve");
    }
}
