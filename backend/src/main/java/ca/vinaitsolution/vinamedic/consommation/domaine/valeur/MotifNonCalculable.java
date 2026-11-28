package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

/**
 * Raison pour laquelle une administration n'entre pas au numérateur DDD (ADR 0047) : ensemble fermé du calcul. Les deux premiers
 * motifs laissent l'administration dans DOT et LOT ; une administration hors séjour connu sort des trois indicateurs.
 */
public enum MotifNonCalculable {
    DDD_ABSENTE, UNITE_NON_CONVERTIBLE, SEJOUR_INCONNU
}
