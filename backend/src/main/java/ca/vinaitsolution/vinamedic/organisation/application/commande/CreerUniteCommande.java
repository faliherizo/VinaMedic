package ca.vinaitsolution.vinamedic.organisation.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.InstallationId;

public record CreerUniteCommande(LocataireId locataire, InstallationId installation, String code, String nom) {
}
