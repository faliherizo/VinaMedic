import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Statut d'une version de résultat de laboratoire (table HL7 0123). */
export type StatutResultat = "PRELIMINAIRE" | "FINAL" | "CORRIGE";

/** Valeur nommée : catalogue du tenant (identifiant) ou antimicrobien (code, abréviation) ; libellés vides si retirée. */
export interface ValeurNommee {
  readonly id: string | null;
  readonly code: string | null;
  readonly abreviation: string | null;
  readonly libelles: Libelles;
}

/** Fenêtre de jours civils, bornes incluses (AAAA-MM-JJ). */
export interface Fenetre {
  readonly du: string;
  readonly au: string;
}

export interface SejourLigneTemps {
  readonly id: string;
  readonly admisLe: string;
  readonly jourAdmission: string;
  readonly sortiLe: string | null;
  readonly jourSortie: string | null;
}

export interface JourAdministre {
  readonly jour: string;
  readonly nombre: number;
  readonly quantiteTotale: number;
  readonly unite: string;
}

/** Antibiotique (molécule × voie) sur une période continue bornée à la fenêtre (VM-08, règle de continuité). */
export interface Antibiotique {
  readonly antimicrobien: ValeurNommee;
  readonly voie: string;
  readonly debut: string;
  readonly fin: string;
  readonly commenceAvant: boolean;
  readonly continueApres: boolean;
  readonly jours: readonly JourAdministre[];
}

export interface VersionCulture {
  readonly numero: number;
  readonly statut: StatutResultat;
  readonly recuLe: string;
  readonly jourReception: string;
  readonly organismes: readonly ValeurNommee[];
}

export interface SensibiliteIsolat {
  readonly antimicrobien: ValeurNommee;
  readonly interpretation: "S" | "I" | "R";
}

export interface Isolat {
  readonly organisme: ValeurNommee;
  readonly statut: string;
  readonly version: number;
  readonly sensibilites: readonly SensibiliteIsolat[];
}

export interface Culture {
  readonly resultatId: string;
  readonly specimen: ValeurNommee;
  readonly preleveLe: string;
  readonly jourPrelevement: string;
  readonly versions: readonly VersionCulture[];
  readonly isolats: readonly Isolat[];
}

export interface Mesure {
  readonly resultatId: string;
  readonly preleveLe: string;
  readonly jour: string;
  readonly valeur: string;
  readonly nombre: number;
  readonly unite: string | null;
  readonly statut: StatutResultat;
}

/** Série d'une analyse suivie que le tenant a désignée (FSC, CRP, créatinine, dosages…). */
export interface Analyse {
  readonly analyse: ValeurNommee;
  readonly mesures: readonly Mesure[];
}

/** Ligne du temps de l'usager (VM-08, EF-12) : quatre familles sur un même axe de jours. */
export interface LigneTemps extends Fenetre {
  readonly patientId: string;
  readonly sejours: readonly SejourLigneTemps[];
  readonly antibiotiques: readonly Antibiotique[];
  readonly cultures: readonly Culture[];
  readonly analyses: readonly Analyse[];
}
