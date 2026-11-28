package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;

/** Modes de connexion offerts par une organisation (avant toute session). */
public record LireModesConnexionRequete(CodeOrganisation organisation) {
}
