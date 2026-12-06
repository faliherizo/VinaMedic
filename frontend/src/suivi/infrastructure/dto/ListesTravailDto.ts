/** Contrat de l'API des listes de travail et du suivi (VM-09, fiche §5) ; un champ facultatif peut être absent ou `null`. */
export interface PageDto<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface ListeTravailDto {
  readonly id: string;
  readonly nom: string;
  readonly nature: "UNITE" | "SPECIALITE" | "PERSONNELLE";
  readonly uniteId?: string | null;
  readonly specialiteCode?: string | null;
  readonly version: number;
}

export interface CodeTraduitDto {
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>> | null;
}

export interface ValeursFiltresListeTravailDto {
  readonly medecins: readonly { readonly code: string; readonly nom: string }[];
  readonly motifs: readonly CodeTraduitDto[];
  readonly specialites: readonly CodeTraduitDto[];
}

export interface OptionsListesTravailDto {
  readonly unites: readonly { readonly id: string; readonly nom: string; readonly installationId: string;
    readonly installationNom: string }[];
  readonly specialites: readonly CodeTraduitDto[];
}

export interface SejourUsagerDto {
  readonly id: string;
  readonly installationId: string;
  readonly uniteId?: string | null;
  readonly dansLUniteDepuis?: string | null;
  readonly admisLe: string;
  readonly sortiLe?: string | null;
  readonly dureeJours: number;
  readonly specialite?: CodeTraduitDto | null;
  readonly medecin?: { readonly code: string; readonly nom: string } | null;
  readonly motif?: CodeTraduitDto | null;
  readonly sexe?: string | null;
  readonly age?: number | null;
}

export interface UsagerListeDto {
  readonly patientId: string;
  readonly origine: "PORTEE" | "AJOUTE";
  readonly entree?: { readonly version: number; readonly annotation?: string | null; readonly modifieeLe: string } | null;
  readonly sejour?: SejourUsagerDto | null;
  readonly alertes: { readonly ouvertes: number; readonly nouvellesDuJour: number; readonly prioriteCode?: string | null;
    readonly prioriteRang?: number | null };
  readonly suivi?: { readonly responsable: string; readonly depuis: string } | null;
}

export interface EntreeListeDto {
  readonly patientId: string;
  readonly estRetire: boolean;
  readonly annotation?: string | null;
  readonly version: number;
}

export interface SuiviUsagerDto {
  readonly estSuivi: boolean;
  readonly responsable?: string | null;
  readonly estMoi?: boolean | null;
  readonly depuis?: string | null;
  readonly version?: number | null;
}

export interface DestinataireSuiviDto {
  readonly id: string;
  readonly nom: string;
}
