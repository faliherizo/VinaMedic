package ca.vinaitsolution.vinamedic.referentiel.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record VerifierIdentifiantRequete(LocataireId locataire, String codeType, String valeurSaisie) {
}
