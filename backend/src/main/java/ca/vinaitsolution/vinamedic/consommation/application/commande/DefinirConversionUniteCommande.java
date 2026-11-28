package ca.vinaitsolution.vinamedic.consommation.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;

/** Conversion saisie : unités source et cible (codes du catalogue des unités), facteur (cible = source × facteur). */
public record DefinirConversionUniteCommande(LocataireId locataire, String uniteSource, String uniteCible, BigDecimal facteur) {
}
