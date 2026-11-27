package ca.vinaitsolution.vinamedic.locataire.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.PrefactureId;

/** Validation d'une préfacture par l'opératrice (MT-10 c, règle 4). */
public record ValiderPrefactureCommande(PrefactureId prefacture, Acteur acteur) {
}
