package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

/** Invariant technique du traitement d'un message : appliqué, acquitté sans effet, ou en exception. */
public enum StatutMessage {
    TRAITE,
    SANS_EFFET,
    EXCEPTION
}
