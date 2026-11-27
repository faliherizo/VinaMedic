package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;

/** La session locale de la personne connectée (tenant et sujet du jeton vérifié) : à renouveler ou à fermer. */
public record SessionLocaleCommande(LocataireId locataire, SujetUtilisateur sujet) {

    public SessionLocaleCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
    }
}
