/** Qui scelle les notes signées du tenant (VM-13d, ADR 0061) : la plateforme, ou le certificat de l'établissement. */
export type StrategieSignature = "PLATEFORME" | "ETABLISSEMENT";

export const STRATEGIES_SIGNATURE: readonly StrategieSignature[] = ["PLATEFORME", "ETABLISSEMENT"];

/** Certificat de l'établissement déclaré pour le tenant : jamais sa clé. */
export interface CertificatEtablissement {
  readonly sujet: string;
  readonly emetteur: string;
  readonly valideDu: string;
  readonly valideAu: string;
  readonly empreinte: string;
}

/** Stratégie de signature du tenant et certificat déclaré, s'il en a un. */
export interface ParametresSignature {
  readonly strategie: StrategieSignature;
  readonly certificat: CertificatEtablissement | null;
}
