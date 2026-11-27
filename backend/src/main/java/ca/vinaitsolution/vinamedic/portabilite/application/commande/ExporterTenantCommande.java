package ca.vinaitsolution.vinamedic.portabilite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record ExporterTenantCommande(LocataireId locataire, String motif, Acteur acteur) {
}
