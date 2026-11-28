package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;
import java.util.Optional;

/**
 * Connexion par compte local (DV-4.5) : organisation, identifiant, mot de passe, et adresse source (second facteur hors réseau,
 * ADR 0045). Jamais journalisée (porte un secret).
 */
public record OuvrirSessionLocaleCommande(CodeOrganisation organisation, SujetUtilisateur identifiant, MotDePasse motDePasse,
                                          Optional<AdresseReseau> origine) {

    public OuvrirSessionLocaleCommande {
        Objects.requireNonNull(organisation, "organisation");
        Objects.requireNonNull(identifiant, "identifiant");
        Objects.requireNonNull(motDePasse, "motDePasse");
        Objects.requireNonNull(origine, "origine");
    }
}
