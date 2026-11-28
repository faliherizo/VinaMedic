package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

/**
 * Raison pour laquelle une administration n'entre pas au numérateur DDD (ADR 0047) : ensemble fermé du calcul. Les deux premiers
 * motifs laissent l'administration dans DOT et LOT ; une administration hors séjour connu sort des trois indicateurs : sans filtre
 * de lieu elle est signalée « séjour inconnu » ; sous un filtre de lieu, « hors séjour, non attribuable à la population filtrée »
 * (comptée au niveau du tenant, jamais imputée à un lieu).
 */
public enum MotifNonCalculable {
    DDD_ABSENTE, UNITE_NON_CONVERTIBLE, SEJOUR_INCONNU, HORS_SEJOUR_NON_ATTRIBUABLE
}
