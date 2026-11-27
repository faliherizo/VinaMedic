package ca.vinaitsolution.vinamedic.locataire.application.requete;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Abonnement d'un tenant (MT-10 b, CA-5). */
public record LireAbonnementRequete(LocataireId locataire) {
}
