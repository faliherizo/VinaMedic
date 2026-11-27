package ca.vinaitsolution.vinamedic.organisation.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.InstallationId;

import java.time.LocalDate;

public record FermerInstallationCommande(LocataireId locataire, InstallationId installation, LocalDate date) {
}
