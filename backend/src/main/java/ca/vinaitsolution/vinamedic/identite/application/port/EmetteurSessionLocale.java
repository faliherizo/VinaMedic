package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.time.Duration;

/**
 * Émission d'une session par compte local (ADR 0039) : identité seule, aucune permission ; génération du compte jointe. L'échéance
 * est la durée demandée (le délai d'inactivité du tenant), sans dépasser la durée maximale d'une session fixée par l'exploitation.
 */
public interface EmetteurSessionLocale {

    SessionLocaleVue emettre(LocataireId locataire, SujetUtilisateur sujet, int generation, Duration duree);
}
