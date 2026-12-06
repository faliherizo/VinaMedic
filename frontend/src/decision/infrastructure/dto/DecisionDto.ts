import type { LieuUsagerDto } from "../../../commun/infrastructure/dto/LieuUsagerDto";

/** Formes JSON de l'API du module decision (VM-10), telles que reçues ; un champ facultatif arrive nul (`null`), ou absent. */
export interface AlerteDto {
  readonly id: string;
  readonly patientId: string;
  readonly regle: { readonly id: string; readonly code: string; readonly libelles: Readonly<Record<string, string>> };
  readonly strategie: string;
  readonly nature: "ALERTE" | "AVERTISSEMENT";
  readonly priorite: { readonly code: string; readonly rang: number };
  readonly etat: "NOUVELLE" | "VUE" | "REPORTEE" | "TRAITEE" | "IMPERTINENTE";
  readonly estNouvelleDuJour: boolean;
  readonly reporteeAu?: string | null;
  readonly motif: { readonly code: string; readonly arguments: Readonly<Record<string, string>> };
  readonly suggestion: Readonly<Record<string, string>>;
  readonly constateLe: string;
  readonly version: number;
  readonly lieu?: LieuUsagerDto | null;
}

export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface OptionsFiltresAlertesDto {
  readonly unites: readonly { readonly id: string; readonly nom: string; readonly installationId: string; readonly installationNom: string }[];
  readonly regles: readonly { readonly code: string; readonly libelles: Readonly<Record<string, string>> }[];
}

export interface PrioriteDto {
  readonly code: string;
  readonly rang: number;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface StrategieDto {
  readonly code: string;
  readonly nature: "ALERTE" | "AVERTISSEMENT";
  readonly parametres: readonly {
    readonly nom: string;
    readonly type: "ENTIER" | "DECIMAL" | "CODE" | "CODES" | "MOLECULES";
    readonly estObligatoire: boolean;
    readonly minimum?: number;
    readonly maximum?: number;
  }[];
}

export interface VersionRegleDto {
  readonly numero: number;
  readonly strategie: string;
  readonly parametres: Readonly<Record<string, string>>;
  readonly priorite: string;
  readonly effetDu: string;
  readonly suggestion: Readonly<Record<string, string>>;
  readonly delaiRearmementJours: number;
  readonly estActive: boolean;
  readonly statut: "BROUILLON" | "APPROUVEE" | "REFUSEE";
  readonly redigePar?: string;
  readonly decidePar?: string;
  readonly motifRefus?: string;
  readonly estEnVigueur: boolean;
}

export interface RegleDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly version: number;
  readonly versions: readonly VersionRegleDto[];
}

export interface RegleCreeeDto {
  readonly id: string;
}

/** Contenu d'une version envoyé au serveur. */
export interface VersionRegleDemandeDto {
  readonly strategie: string;
  readonly parametres: Readonly<Record<string, string>>;
  readonly priorite: string;
  readonly effetDu: string | null;
  readonly suggestion: Readonly<Record<string, string>>;
  readonly delaiRearmementJours: number | null;
  readonly estActive: boolean;
}
