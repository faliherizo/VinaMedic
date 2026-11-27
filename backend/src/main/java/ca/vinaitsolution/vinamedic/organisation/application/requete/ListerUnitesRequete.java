package ca.vinaitsolution.vinamedic.organisation.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.InstallationId;

public record ListerUnitesRequete(LocataireId locataire, InstallationId installation) {
}
