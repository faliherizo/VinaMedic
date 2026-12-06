package ca.vinaitsolution.vinamedic.parcours.application.critere;

/** Tris permis de la liste des séjours (ST-16 a, règle 6) : liste blanche, jamais une colonne tirée du texte reçu. */
public enum ChampTriSejour {
    ADMISSION,
    DUREE,
    SPECIALITE,
    MEDECIN,
    AGE,
    /** Raison d'admission (PV2-3), par code reçu (VM-19, EF-17). */
    RAISON
}
