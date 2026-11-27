package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.Map;

/**
 * Ajout d'un antimicrobien au référentiel du tenant (VM-01, CA-1) par {@code auteur}, auteur de la révision initiale (ADR 0040) ;
 * les champs sont validés par leurs objets valeur.
 */
public record CreerAntimicrobienCommande(LocataireId locataire, String code, Map<String, String> libelles, String abreviation,
                                         String codeAtc, Acteur auteur) {
}
