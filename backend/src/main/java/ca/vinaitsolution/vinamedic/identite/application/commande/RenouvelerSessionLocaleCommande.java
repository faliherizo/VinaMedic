package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.time.Instant;
import java.util.Objects;

/** Renouvellement de la session locale de la personne connectée, avec l'instant de l'authentification qui l'a ouverte. */
public record RenouvelerSessionLocaleCommande(LocataireId locataire, SujetUtilisateur sujet, Instant authentifieLe) {

    public RenouvelerSessionLocaleCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(authentifieLe, "authentifieLe");
    }
}
