package ca.vinaitsolution.vinamedic.notification.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Map;

public record DefinirDestinatairesCommande(LocataireId locataire, Map<String, List<String>> destinataires, Acteur auteur) {
}
