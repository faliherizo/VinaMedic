import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Type de chirurgie du catalogue désigné du tenant (VM-11). */
export interface TypeChirurgie {
  readonly code: string;
  readonly libelles: Libelles;
}

/**
 * Cas chirurgical dont l'antibioprophylaxie est jugée (EF-28) : type, heures locales d'incision et de fin (AAAA-MM-JJTHH:MM[:SS]),
 * auteur de la saisie nommé, annulation et version (ETag).
 */
export interface Chirurgie {
  readonly id: string;
  readonly patientId: string;
  readonly type: TypeChirurgie;
  readonly incisionLe: string;
  readonly finLe: string;
  readonly saisiePar: string | null;
  readonly estAnnulee: boolean;
  readonly motifAnnulation: string | null;
  readonly version: number;
}

/** Cas saisi à l'écran ; un champ vide est envoyé nul, le serveur nomme le champ. */
export interface SaisieChirurgie {
  readonly patientId: string;
  readonly typeChirurgie: string;
  readonly incisionLe: string;
  readonly finLe: string;
}

/** Période d'incision, jours ISO inclus. */
export interface Periode {
  readonly du: string;
  readonly au: string;
}

/** Conformité d'une règle d'antibioprophylaxie sur la période ; taux en pourcentage, nul sans chirurgie jugée. */
export interface ConformiteRegle {
  readonly regle: { readonly id: string; readonly code: string; readonly libelles: Libelles };
  readonly strategie: string;
  readonly jugees: number;
  readonly conformes: number;
  readonly nonConformes: number;
  readonly sansObjet: number;
  readonly tauxConformite: number | null;
}

/** Surveillance qualitative de l'antibioprophylaxie d'une période (EF-28). */
export interface ConformiteProphylaxie {
  readonly du: string;
  readonly au: string;
  readonly chirurgies: number;
  readonly regles: readonly ConformiteRegle[];
}
