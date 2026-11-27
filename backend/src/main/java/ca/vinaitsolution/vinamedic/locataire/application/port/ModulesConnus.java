package ca.vinaitsolution.vinamedic.locataire.application.port;

import ca.vinaitsolution.vinamedic.locataire.domaine.politique.PolitiqueActivationModules;

/** Modules déclarés par le code, socle et dépendances de la configuration (MT-10 a, ADR 0019). */
public interface ModulesConnus {

    PolitiqueActivationModules politique();
}
