package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

/**
 * Nature d'une entrée de l'historique (ADR 0052) : invariant fermé du code, qui décrit l'opération sur l'historique et non
 * l'intervention (types et résultats restent des catalogues du tenant).
 */
public enum NatureEntree {
    CONSIGNATION,
    SUIVI,
    CORRECTION
}
