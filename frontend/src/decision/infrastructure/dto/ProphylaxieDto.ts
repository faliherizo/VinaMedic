/** Formes JSON de l'antibioprophylaxie (VM-11), telles que reçues ; les champs facultatifs nuls sont omis par le serveur. */
export interface TypeChirurgieDto {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface ChirurgieDto {
  readonly id: string;
  readonly patientId: string;
  readonly typeChirurgie: TypeChirurgieDto;
  readonly incisionLe: string;
  readonly finLe: string;
  readonly source: string;
  readonly saisiePar?: string | null;
  readonly saisieLe: string;
  readonly estAnnulee: boolean;
  readonly annuleeLe?: string | null;
  readonly motifAnnulation?: string | null;
  readonly version: number;
}

export interface ChirurgieSaisieDto {
  readonly id: string;
}

/** Cas envoyé au serveur ; un champ vide est nul et le serveur nomme le champ. */
export interface SaisieChirurgieDemandeDto {
  readonly patientId: string;
  readonly typeChirurgie: string | null;
  readonly incisionLe: string | null;
  readonly finLe: string | null;
}

export interface ConformiteRegleDto {
  readonly regle: { readonly id: string; readonly code: string; readonly libelles: Readonly<Record<string, string>> };
  readonly strategie: string;
  readonly jugees: number;
  readonly conformes: number;
  readonly nonConformes: number;
  readonly sansObjet: number;
  readonly tauxConformite?: number | null;
}

export interface ConformiteProphylaxieDto {
  readonly du: string;
  readonly au: string;
  readonly chirurgies: number;
  readonly regles: readonly ConformiteRegleDto[];
}
