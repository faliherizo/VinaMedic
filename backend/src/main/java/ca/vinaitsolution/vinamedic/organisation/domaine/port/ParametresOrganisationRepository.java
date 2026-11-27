package ca.vinaitsolution.vinamedic.organisation.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.domaine.entite.ParametresOrganisation;

/** Un seul jeu de paramètres par tenant ; un tenant sans paramètres reçoit les paramètres initiaux. */
public interface ParametresOrganisationRepository {

    ParametresOrganisation charger(LocataireId locataire);

    void enregistrer(ParametresOrganisation parametres);
}
