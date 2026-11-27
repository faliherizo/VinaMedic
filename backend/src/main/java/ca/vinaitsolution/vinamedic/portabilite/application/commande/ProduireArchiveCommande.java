package ca.vinaitsolution.vinamedic.portabilite.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.io.OutputStream;

/** Archive d'un export déjà consigné, écrite dans {@code sortie}. */
public record ProduireArchiveCommande(LocataireId locataire, OutputStream sortie) {
}
