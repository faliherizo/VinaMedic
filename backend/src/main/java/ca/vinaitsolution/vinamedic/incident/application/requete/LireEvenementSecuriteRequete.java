package ca.vinaitsolution.vinamedic.incident.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record LireEvenementSecuriteRequete(LocataireId locataire, String evenement) {
}
