export interface PatientResumeDto {
  readonly id: string;
  readonly nom: string;
  readonly prenom: string;
  readonly dateNaissance: string;
  readonly etatIdentite: string;
}

export interface IdentifiantMasqueDto {
  readonly id: string;
  readonly typeIdentifiantId: string;
  readonly installationId: string | null;
  readonly valeurMasquee: string;
}

export interface PatientDto extends PatientResumeDto {
  readonly identifiants: readonly IdentifiantMasqueDto[];
  readonly sexeId?: string | null;
}

export interface ParametresPatientDto {
  readonly catalogueSexesId?: string | null;
  readonly catalogues: readonly { readonly id: string; readonly code: string; readonly libelles: Readonly<Record<string, string>> }[];
  readonly sexes: readonly { readonly id: string; readonly code: string; readonly libelles: Readonly<Record<string, string>>;
    readonly estEnVigueur: boolean }[];
}

export interface PagePatientsDto {
  readonly elements: readonly PatientResumeDto[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface ValeurDemasqueeDto {
  readonly valeur: string;
}

/** Type d'identifiant du référentiel du tenant, réduit aux champs lus par le client. */
export interface TypeIdentifiantDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly estActif: boolean;
}
