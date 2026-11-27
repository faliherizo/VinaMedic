package ca.vinaitsolution.vinamedic.audit.application.commande;

import ca.vinaitsolution.vinamedic.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

public record JournaliserModificationCommande(LocataireId locataire, Modification modification) {
}
