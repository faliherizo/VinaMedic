package ca.vinaitsolution.vinamedic.configuration.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Complément d'aide d'un écran du tenant. */
public record LireComplementAideRequete(LocataireId locataire, String cle) {
}
