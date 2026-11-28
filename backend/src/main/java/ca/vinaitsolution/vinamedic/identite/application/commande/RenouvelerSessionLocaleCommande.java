package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Renouvellement de la session de la personne connectée : instant de l'authentification qui l'a ouverte, méthode, second facteur
 * vérifié ou non, et adresse de la demande (une session sans second facteur n'est pas renouvelée hors réseau, ADR 0045).
 */
public record RenouvelerSessionLocaleCommande(LocataireId locataire, SujetUtilisateur sujet, Instant authentifieLe,
                                              MethodeAuthentification methode, boolean avecSecondFacteur,
                                              Optional<AdresseReseau> origine) {

    public RenouvelerSessionLocaleCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(authentifieLe, "authentifieLe");
        Objects.requireNonNull(methode, "methode");
        Objects.requireNonNull(origine, "origine");
    }
}
