package ca.vinaitsolution.vinamedic.referentiel.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ListerTypesIdentifiantRequete(LocataireId locataire, boolean actifsSeulement) {
}
