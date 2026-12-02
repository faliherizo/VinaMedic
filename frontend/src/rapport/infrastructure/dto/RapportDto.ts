/** Formes échangées avec `/api/v1/rapport` (contrat OpenAPI). */
export interface TypeRapportDto {
  readonly type: string;
  readonly filtres: readonly string[];
  readonly regroupements: readonly string[];
}

export interface TableauRapportDto {
  readonly type: string;
  readonly colonnes: readonly { readonly code: string; readonly nature: string }[];
  readonly lignes: readonly (readonly string[])[];
  /** Absent d'une réponse sans synthèse. */
  readonly syntheses?: readonly { readonly code: string; readonly valeur?: string | null; readonly points: number }[];
}

export interface ExecutionRapportDto {
  readonly type: string;
  readonly filtres: Readonly<Record<string, readonly string[]>>;
  readonly regroupement: string | null;
  readonly du: string | null;
  readonly au: string | null;
  readonly joursGlissants: number | null;
}

export interface ModeleRapportDemandeDto extends ExecutionRapportDto {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface ModeleRapportDto extends ModeleRapportDemandeDto {
  readonly id: string;
  readonly version: number;
}

export interface ValeurFiltreDto {
  readonly valeur: string;
  readonly libelles: Readonly<Record<string, string>>;
}
