package ca.vinaitsolution.vinamedic.commun.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Set;

/** Modules fonctionnels désactivés pour un tenant par la console de la plateforme (MT-10 a, ADR 0019) ; vide : tous actifs. */
public interface ModulesInactifs {

    Set<String> modulesInactifs(LocataireId locataire);
}
