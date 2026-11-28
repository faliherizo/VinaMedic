package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

/**
 * Nature d'une ligne de l'historique des administrations — invariant du cycle de vie, pas une donnée du tenant : une
 * administration reçue, ou une correction reçue plus tard qui la clôt sans la réécrire (ADR 0042).
 */
public enum ActionAdministration {
    AJOUT,
    REMPLACEMENT,
    ANNULATION
}
