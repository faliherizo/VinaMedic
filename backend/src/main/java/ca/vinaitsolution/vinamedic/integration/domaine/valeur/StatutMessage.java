package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

/**
 * Invariant technique du traitement d'un message : réservé (trace posée en tête de l'unité de travail, jamais validée sous cet
 * état, VM-04), appliqué, acquitté sans effet, ou en exception.
 */
public enum StatutMessage {
    RECU,
    TRAITE,
    SANS_EFFET,
    EXCEPTION
}
