/**
 * Qui scelle les notes signées du tenant (VM-13d, ADR 0061 ; VM-13e, ADR 0062) : la plateforme, le certificat de l'établissement ou
 * le cachet VinaSign de l'organisation.
 */
export type StrategieSignature = "PLATEFORME" | "ETABLISSEMENT" | "VINASIGN";

export const STRATEGIES_SIGNATURE: readonly StrategieSignature[] = ["PLATEFORME", "ETABLISSEMENT", "VINASIGN"];

/** Certificat de l'établissement déclaré pour le tenant : jamais sa clé. */
export interface CertificatEtablissement {
  readonly sujet: string;
  readonly emetteur: string;
  readonly valideDu: string;
  readonly valideAu: string;
  readonly empreinte: string;
}

/** Application VinaSign déclarée pour le tenant (VM-13e) : serveur et identifiant client, jamais la clé. */
export interface ApplicationVinaSign {
  readonly serveur: string;
  readonly clientId: string;
}

/** Stratégie de signature du tenant, certificat et application VinaSign déclarés, s'il en a. */
export interface ParametresSignature {
  readonly strategie: StrategieSignature;
  readonly certificat: CertificatEtablissement | null;
  readonly vinaSign: ApplicationVinaSign | null;
}
