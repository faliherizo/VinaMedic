package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

/**
 * Manière dont une liste lit l'ADT (VM-09, EF-09) : type fermé du code, comme une stratégie (08_referentiels_dynamiques §1). L'unité
 * et la spécialité visées sont, elles, des données du tenant.
 */
public enum NaturePortee {
    /** Usagers dont le séjour en cours se trouve dans une unité (unité de soins ou clinique ambulatoire). */
    UNITE,
    /** Usagers dont le séjour en cours porte une spécialité médicale (code reçu de l'ADT). */
    SPECIALITE,
    /** Usagers ajoutés un à un. */
    PERSONNELLE
}
