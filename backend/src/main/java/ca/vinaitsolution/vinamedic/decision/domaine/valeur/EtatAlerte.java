package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

/** États d'une alerte (EF-11) : ouverte (nouvelle, vue, reportée) ou close (traitée, impertinente). */
public enum EtatAlerte {
    NOUVELLE,
    VUE,
    REPORTEE,
    TRAITEE,
    IMPERTINENTE;

    /** Une alerte ouverte bloque toute autre alerte de la même clé usager × règle (dédoublonnage). */
    public boolean estOuverte() {
        return this == NOUVELLE || this == VUE || this == REPORTEE;
    }
}
