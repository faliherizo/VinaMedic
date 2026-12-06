import type { LieuUsagerDto } from "../../../commun/infrastructure/dto/LieuUsagerDto";

/**
 * Formes JSON de l'API du module intervention (VM-12), telles que reçues ; un champ facultatif nul peut être omis par le
 * serveur ou rendu `null`.
 */
export interface ValeurInterventionDto {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface ValeurProposeeDto extends ValeurInterventionDto {
  readonly estEnVigueur: boolean;
}

export interface CataloguesInterventionDto {
  readonly types: readonly ValeurProposeeDto[];
  readonly resultats: readonly ValeurProposeeDto[];
}

export interface InterventionResumeDto {
  readonly id: string;
  readonly patientId: string;
  readonly alerteId?: string | null;
  readonly du: string;
  readonly type: ValeurInterventionDto;
  readonly resultat?: ValeurInterventionDto | null;
  readonly recommandation: string;
  readonly consigneeLe: string;
  readonly consigneePar?: string | null;
  readonly dernierSuiviDu?: string | null;
  readonly entrees: number;
  readonly version: number;
  readonly lieu?: LieuUsagerDto | null;
}

export interface EntreeInterventionDto {
  readonly rang: number;
  readonly nature: "CONSIGNATION" | "SUIVI" | "CORRECTION";
  readonly datee: string;
  readonly le: string;
  readonly par?: string | null;
  readonly type?: ValeurInterventionDto | null;
  readonly resultat?: ValeurInterventionDto | null;
  readonly texte?: string | null;
  readonly motif?: string | null;
}

export interface InterventionDto extends InterventionResumeDto {
  readonly historique: readonly EntreeInterventionDto[];
}

export interface PageInterventionsDto {
  readonly elements: readonly InterventionResumeDto[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface InterventionConsigneeDto {
  readonly id: string;
}

/** Alerte du module decision, réduite à ce que la consignation affiche et à sa version. */
export interface AlerteATraiterDto {
  readonly id: string;
  readonly patientId: string;
  readonly regle: { readonly code: string; readonly libelles: Readonly<Record<string, string>> };
  readonly motif: { readonly code: string; readonly arguments: Readonly<Record<string, string>> };
  readonly version: number;
}

export interface OptionsFiltresInterventionsDto {
  readonly unites: readonly { readonly id: string; readonly nom: string; readonly installationId: string; readonly installationNom: string }[];
}
