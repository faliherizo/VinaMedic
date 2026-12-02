import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Type de rapport du catalogue (EF-07) : filtres admis et regroupements proposés, le premier par défaut. */
export interface TypeRapport {
  readonly type: string;
  readonly filtres: readonly string[];
  readonly regroupements: readonly string[];
}

/** Filtres combinés à valeurs multiples (EF-04) : nom du filtre → valeurs. */
export type FiltresRapport = Readonly<Record<string, readonly string[]>>;

/** Rapport ad hoc (EF-05) : type, période fixe, filtres et regroupement (vide : celui par défaut du type). */
export interface CriteresRapport {
  readonly type: string;
  readonly du: string;
  readonly au: string;
  readonly filtres: FiltresRapport;
  readonly regroupement: string;
}

export type NatureColonne = "TEXTE" | "NOMBRE";

export interface ColonneRapport {
  readonly code: string;
  readonly nature: NatureColonne;
}

/** Synthèse d'un tableau (ex. coefficient de corrélation, ADR 0056) : valeur neutre ou nulle (non calculable), nombre de points. */
export interface SyntheseRapport {
  readonly code: string;
  readonly valeur: string | null;
  readonly points: number;
}

/** Tableau d'un rapport : nombres en notation décimale neutre (point), cellule vide = non calculable. */
export interface TableauRapport {
  readonly type: string;
  readonly colonnes: readonly ColonneRapport[];
  readonly lignes: readonly (readonly string[])[];
  readonly syntheses: readonly SyntheseRapport[];
}

/** Période d'un rapport préconfiguré : fixe (du, au) ou glissante (les N derniers jours à l'exécution). */
export type PeriodeModele = { readonly du: string; readonly au: string } | { readonly joursGlissants: number };

/** Rapport préconfiguré (EF-05). */
export interface ModeleRapport {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly type: string;
  readonly filtres: FiltresRapport;
  readonly regroupement: string;
  readonly periode: PeriodeModele;
  readonly version: number;
}

export type SaisieModeleRapport = Omit<ModeleRapport, "id" | "version">;

export type FormatExport = "csv" | "xlsx" | "pdf";

export const FORMATS_EXPORT: readonly FormatExport[] = ["csv", "xlsx", "pdf"];

/** Valeur proposée à un filtre (VM-15b) : celle envoyée au calcul, et ses libellés par langue. */
export interface ValeurFiltre {
  readonly valeur: string;
  readonly libelles: Libelles;
}

/** Ce qu'un export reproduit : les critères d'un rapport ad hoc, ou un modèle que le serveur résout lui-même au jour (VM-15b). */
export type SourceExport = { readonly criteres: CriteresRapport } | { readonly modele: string };
