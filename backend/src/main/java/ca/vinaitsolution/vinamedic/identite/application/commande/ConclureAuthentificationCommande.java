package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;
import java.util.Optional;

/** Mot de passe juste (compte local ou annuaire) : la session, ou le second facteur si l'adresse source n'est pas interne. */
public record ConclureAuthentificationCommande(LocataireId locataire, SujetUtilisateur sujet, DefiSecondFacteur.Porteur porteur,
                                               Optional<AdresseReseau> origine) {

    public ConclureAuthentificationCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(sujet, "sujet");
        Objects.requireNonNull(porteur, "porteur");
        Objects.requireNonNull(origine, "origine");
    }
}
