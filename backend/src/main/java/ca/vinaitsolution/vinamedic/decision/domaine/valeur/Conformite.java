package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

/**
 * Jugement d'une chirurgie par une règle d'antibioprophylaxie (EF-28) : conforme, non conforme, ou sans objet (type de chirurgie
 * non visé par la règle, ou aucune dose à juger pour ce critère).
 */
public enum Conformite {
    CONFORME,
    NON_CONFORME,
    SANS_OBJET
}
