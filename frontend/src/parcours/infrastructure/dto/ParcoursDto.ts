export interface MouvementDto {
  readonly uniteId: string;
  readonly debut: string;
  readonly nature: "ADMISSION" | "TRANSFERT" | "SORTIE";
  readonly annuleLe?: string | null;
}

export interface SejourDto {
  readonly id: string;
  readonly installationId: string;
  readonly numeroVisite: string;
  readonly admisLe: string;
  readonly sortiLe?: string | null;
  readonly uniteCouranteId?: string | null;
  readonly mouvements: readonly MouvementDto[];
  readonly clinique?: CliniqueDto | null;
}

export interface CodeCliniqueDto {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface CliniqueDto {
  readonly medecinTraitant?: { readonly code: string; readonly nom: string } | null;
  readonly specialite?: CodeCliniqueDto | null;
  readonly raisonAdmission?: CodeCliniqueDto | null;
  readonly diagnostic?: { readonly code: string; readonly libelle: string; readonly systeme: string } | null;
}

export interface InstallationDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly estActive?: boolean;
}

export interface UniteDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

export interface SejourListeDto {
  readonly id: string;
  readonly patientId: string;
  readonly numeroVisite: string;
  readonly admisLe: string;
  readonly sortiLe?: string | null;
  readonly dureeJours: number;
  readonly clinique?: CliniqueDto | null;
  readonly profil?: { readonly sexe?: string | null; readonly age?: number | null } | null;
}

export interface PageSejoursDto {
  readonly elements: readonly SejourListeDto[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface ReadmissionDto {
  readonly sejourIndex: string;
  readonly visiteIndex: string;
  readonly sortiLe: string;
  readonly patientId: string;
  /** Absents quand l'installation de réadmission est hors de la portée de l'utilisateur (MT-07). */
  readonly sejourReadmission?: string;
  readonly installationReadmission?: string;
  readonly readmisLe: string;
  readonly joursEcart: number;
}

export interface ReadmissionsDto {
  readonly sejoursIndex: number;
  readonly readmissions: number;
  readonly taux?: number | null;
  readonly delaiJours: number;
  readonly elements: readonly ReadmissionDto[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}
