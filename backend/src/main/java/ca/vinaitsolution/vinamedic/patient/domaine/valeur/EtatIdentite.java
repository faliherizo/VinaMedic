package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

/**
 * Invariant technique du rapprochement d'identité : provisoire (saisie ou source non rapprochée), confirmée, fusionnée
 * dans un autre patient. Ce n'est pas une liste métier configurable.
 */
public enum EtatIdentite {
    PROVISOIRE,
    CONFIRMEE,
    FUSIONNEE
}
