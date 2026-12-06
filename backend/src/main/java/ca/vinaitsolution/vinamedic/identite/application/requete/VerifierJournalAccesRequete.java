package ca.vinaitsolution.vinamedic.identite.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Vérification de la chaîne du journal des accès du tenant (EF-34, VM-21). */
public record VerifierJournalAccesRequete(LocataireId locataire) {
}
