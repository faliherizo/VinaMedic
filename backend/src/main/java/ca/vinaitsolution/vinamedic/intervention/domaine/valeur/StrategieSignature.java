package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

/** Qui scelle les notes signées du tenant (VM-13d, ADR 0061) : la plateforme (par défaut) ou le certificat de l'établissement. */
public enum StrategieSignature {
    /** Sceau Ed25519 de la plateforme (ADR 0054). */
    PLATEFORME,
    /** Cachet du certificat X.509 émis par l'infrastructure à clés de l'établissement ; le PDF porte une signature PAdES. */
    ETABLISSEMENT
}
