package ca.vinaitsolution.vinamedic.commun.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;

/** Personne authentifiée de la requête en cours. */
public interface ContexteUtilisateur {

    /** @throws IllegalStateException hors d'une requête authentifiée */
    Acteur acteur();
}
