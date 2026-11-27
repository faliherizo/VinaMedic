package ca.vinaitsolution.vinamedic.locataire.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Modules d'un tenant et leur état (MT-10 a, CA-1). */
public record LireModulesLocataireRequete(LocataireId locataire) {
}
