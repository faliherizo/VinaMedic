package ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur;

/** Les trois reprises permises du référentiel (ADR 0057) ; aucune autre réécriture de l'historique n'existe. */
public enum NatureReprise {

    /** Une DDD qui n'a pas encore pris effet est retirée. */
    ANNULATION_DDD,
    /** Une DDD déjà en vigueur reçoit une autre quantité ou unité, même voie et même date d'effet. */
    CORRECTION_DDD,
    /** Le retrait programmé de la dernière période de surveillance est effacé : elle redevient en cours. */
    ANNULATION_RETRAIT
}
