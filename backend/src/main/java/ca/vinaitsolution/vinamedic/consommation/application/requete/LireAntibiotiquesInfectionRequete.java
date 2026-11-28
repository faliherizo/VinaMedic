package ca.vinaitsolution.vinamedic.consommation.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreInfectionVue;

/** Usager (UUID textuel) et fenêtres autour de la date de l'épisode. */
public record LireAntibiotiquesInfectionRequete(LocataireId locataire, String patientId, FenetreInfectionVue fenetre) {
}
