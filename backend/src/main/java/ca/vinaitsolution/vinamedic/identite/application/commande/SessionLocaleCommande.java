package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;

/** La session de la personne connectée (tenant, sujet et méthode du jeton vérifié) : à fermer. */
public record SessionLocaleCommande(LocataireId locataire, SujetUtilisateur sujet, MethodeAuthentification methode) {

    public SessionLocaleCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(methode, "methode");
    }
}
