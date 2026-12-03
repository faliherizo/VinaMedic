package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

/**
 * Qui scelle les notes signées du tenant (VM-13d, ADR 0061 ; VM-13e, ADR 0062) : la plateforme (par défaut), le certificat de
 * l'établissement ou le cachet VinaSign de l'organisation.
 */
public enum StrategieSignature {
    /** Sceau Ed25519 de la plateforme (ADR 0054). */
    PLATEFORME,
    /** Cachet du certificat X.509 émis par l'infrastructure à clés de l'établissement ; le PDF porte une signature PAdES. */
    ETABLISSEMENT,
    /** Cachet de l'organisation chez VinaSign, sur l'empreinte seule, horodaté RFC 3161 ; le PDF porte une signature PAdES. */
    VINASIGN
}
