package ca.vinaitsolution.vinamedic.pharmacie.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

import java.util.Map;

/** Nouvelle description d'un antimicrobien (VM-01, CA-2) : libellés, abréviation, code ATC ; le code local ne change pas. */
public record ModifierAntimicrobienCommande(LocataireId locataire, AntimicrobienId id, Map<String, String> libelles,
                                            String abreviation, String codeAtc) {
}
