package ca.vinaitsolution.vinamedic.decision.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;

/** L'alerte de cet usager est traitée par une intervention (VM-12), sur la version lue de l'alerte. */
public record TraiterAlerteCommande(LocataireId locataire, AlerteId alerte, PatientRef patient, Modification modification) {
}
