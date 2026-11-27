package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

/**
 * Code d'accusé HL7 v2 en mode original (table HL7 0008, ST-15 règle 5) : codes du protocole, pas des valeurs fonctionnelles.
 * AA : appliqué ou acquitté ; AE : en erreur, journalisé, à ne pas renvoyer tel quel ; AR : rejeté, rien n'est journalisé.
 */
public enum CodeAccuse {
    AA, AE, AR
}
