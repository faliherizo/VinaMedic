package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

/** Issue d'un message rejoué dans un lot de migration (ST-10, règle 3). */
public enum IssueMessageLot {
    TRAITE,
    SANS_EFFET,
    DOUBLON,
    REJETE
}
