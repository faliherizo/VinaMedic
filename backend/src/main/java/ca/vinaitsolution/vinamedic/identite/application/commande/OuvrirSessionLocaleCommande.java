package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

/** Connexion par compte local (DV-4.5) : organisation, identifiant et mot de passe. Jamais journalisée (porte un secret). */
public record OuvrirSessionLocaleCommande(CodeOrganisation organisation, SujetUtilisateur identifiant, MotDePasse motDePasse) {
}
