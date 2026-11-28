/** Contrat `consulterLigneTempsPatient` (VM-08 §6) : les facultatifs sont `null` ou absents quand ils sont vides. */
export interface LibelleLigneTempsDto {
  readonly id?: string | null;
  readonly code?: string | null;
  readonly abreviation?: string | null;
  readonly libelles?: Readonly<Record<string, string>> | null;
}

export interface SejourLigneTempsDto {
  readonly id: string;
  readonly admisLe: string;
  readonly jourAdmission: string;
  readonly sortiLe?: string | null;
  readonly jourSortie?: string | null;
}

export interface JourAdministreDto {
  readonly jour: string;
  readonly nombre: number;
  readonly quantiteTotale: number;
  readonly unite: string;
}

export interface AntibiotiqueLigneTempsDto {
  readonly antimicrobien: LibelleLigneTempsDto;
  readonly voie: string;
  readonly debut: string;
  readonly fin: string;
  readonly commenceAvant: boolean;
  readonly continueApres: boolean;
  readonly jours: readonly JourAdministreDto[];
}

export interface VersionCultureLigneTempsDto {
  readonly numero: number;
  readonly statut: "PRELIMINAIRE" | "FINAL" | "CORRIGE";
  readonly recuLe: string;
  readonly jourReception: string;
  readonly organismes: readonly LibelleLigneTempsDto[];
}

export interface IsolatLigneTempsDto {
  readonly organisme: LibelleLigneTempsDto;
  readonly statut: string;
  readonly version: number;
  readonly sensibilites: readonly { readonly antimicrobien: LibelleLigneTempsDto; readonly interpretation: "S" | "I" | "R" }[];
}

export interface CultureLigneTempsDto {
  readonly resultatId: string;
  readonly specimen: LibelleLigneTempsDto;
  readonly preleveLe: string;
  readonly jourPrelevement: string;
  readonly versions: readonly VersionCultureLigneTempsDto[];
  readonly isolats: readonly IsolatLigneTempsDto[];
}

export interface MesureLigneTempsDto {
  readonly resultatId: string;
  readonly preleveLe: string;
  readonly jour: string;
  readonly valeur: string;
  readonly nombre: number;
  readonly unite?: string | null;
  readonly statut: "PRELIMINAIRE" | "FINAL" | "CORRIGE";
}

export interface LigneTempsDto {
  readonly patientId: string;
  readonly du: string;
  readonly au: string;
  readonly sejours: readonly SejourLigneTempsDto[];
  readonly antibiotiques: readonly AntibiotiqueLigneTempsDto[];
  readonly cultures: readonly CultureLigneTempsDto[];
  readonly analyses: readonly { readonly analyse: LibelleLigneTempsDto; readonly mesures: readonly MesureLigneTempsDto[] }[];
}
