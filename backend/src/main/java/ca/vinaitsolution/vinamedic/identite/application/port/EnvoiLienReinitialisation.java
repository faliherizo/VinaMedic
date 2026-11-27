package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.JetonReinitialisation;

import java.time.Duration;

/**
 * Remise du lien de réinitialisation à la personne (courriel), avec sa durée de validité. Asynchrone : la réponse à la demande ne
 * dépend ni de l'existence du compte ni de la durée de l'envoi (anti-énumération).
 */
public interface EnvoiLienReinitialisation {

    void envoyer(CourrielCompte courriel, CodeOrganisation organisation, JetonReinitialisation jeton, Duration validite);
}
