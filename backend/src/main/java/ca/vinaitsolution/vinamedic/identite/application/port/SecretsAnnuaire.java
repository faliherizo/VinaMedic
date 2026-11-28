package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Secrets des comptes de service des annuaires, au coffre (ADR 0045) : l'API ne dit que s'ils sont fournis, jamais leur valeur. */
public interface SecretsAnnuaire {

    boolean estConfigure(LocataireId locataire);
}
