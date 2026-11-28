package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

/**
 * Forme d'un paramètre de règle : entier, décimal, code, liste de codes séparés par des virgules, ou liste de codes
 * d'antimicrobiens (chacun vérifié dans le référentiel du tenant, VM-01).
 */
public enum TypeParametre {
    ENTIER,
    DECIMAL,
    CODE,
    CODES,
    MOLECULES
}
