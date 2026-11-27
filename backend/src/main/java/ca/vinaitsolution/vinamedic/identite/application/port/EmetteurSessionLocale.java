package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PeriodeSession;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

/**
 * Émission d'une session par compte local (ADR 0039) : identité seule, aucune permission ; génération du compte et instant
 * d'authentification joints. L'échéance est la plus proche de l'inactivité et de la durée absolue (plateforme, resserrée par le
 * tenant).
 */
public interface EmetteurSessionLocale {

    SessionLocaleVue emettre(LocataireId locataire, SujetUtilisateur sujet, int generation, PeriodeSession periode);
}
