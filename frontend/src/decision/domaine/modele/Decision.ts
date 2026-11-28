import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Page d'une liste paginée côté serveur. */
export interface PageDe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export type EtatAlerte = "NOUVELLE" | "VUE" | "REPORTEE" | "TRAITEE" | "IMPERTINENTE";

/** Alerte (EF-11) : usager, règle, priorité (code, rang), état, motif (code et arguments), suggestion de la règle, version (ETag). */
export interface Alerte {
  readonly id: string;
  readonly patientId: string;
  readonly regle: { readonly id: string; readonly code: string; readonly libelles: Libelles };
  readonly strategie: string;
  readonly nature: "ALERTE" | "AVERTISSEMENT";
  readonly priorite: { readonly code: string; readonly rang: number };
  readonly etat: EtatAlerte;
  readonly estNouvelleDuJour: boolean;
  readonly reporteeAu: string | null;
  readonly motif: { readonly code: string; readonly arguments: Readonly<Record<string, string>> };
  readonly suggestion: Libelles;
  readonly constateLe: string;
  readonly version: number;
}

/** Échelon de l'échelle de priorité du tenant (catalogue désigné). */
export interface Priorite {
  readonly code: string;
  readonly rang: number;
  readonly libelles: Libelles;
}

export type TypeParametre = "ENTIER" | "DECIMAL" | "CODE" | "CODES" | "MOLECULES";

/** Paramètre déclaré par une stratégie. */
export interface ParametreStrategie {
  readonly nom: string;
  readonly type: TypeParametre;
  readonly estObligatoire: boolean;
  readonly minimum: number | null;
  readonly maximum: number | null;
}

/** Stratégie de dépistage livrée et ses paramètres. */
export interface Strategie {
  readonly code: string;
  readonly nature: "ALERTE" | "AVERTISSEMENT";
  readonly parametres: readonly ParametreStrategie[];
}

export type StatutVersion = "BROUILLON" | "APPROUVEE" | "REFUSEE";

/** Version d'une règle (ajout seul) : contenu, statut, rédacteur et décideur nommés, et si elle s'applique aujourd'hui. */
export interface VersionRegle {
  readonly numero: number;
  readonly strategie: string;
  readonly parametres: Readonly<Record<string, string>>;
  readonly priorite: string;
  readonly effetDu: string;
  readonly suggestion: Libelles;
  readonly delaiRearmementJours: number;
  readonly estActive: boolean;
  readonly statut: StatutVersion;
  readonly redigePar: string | null;
  readonly decidePar: string | null;
  readonly motifRefus: string | null;
  readonly estEnVigueur: boolean;
}

/** Règle de dépistage du tenant, sa version d'agrégat (ETag) et ses versions. */
export interface RegleDepistage {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
  readonly version: number;
  readonly versions: readonly VersionRegle[];
}

/** Contenu d'un brouillon saisi à l'écran. */
export interface ContenuSaisi {
  readonly strategie: string;
  readonly parametres: Readonly<Record<string, string>>;
  readonly priorite: string;
  readonly effetDu: string;
  readonly suggestionFrancais: string;
  readonly suggestionAnglais: string;
  readonly delaiRearmementJours: string;
  readonly estActive: boolean;
}

/** Nouvelle règle : code, nom (fr-CA, en-CA facultatif) et contenu de son premier brouillon. */
export interface NouvelleRegle {
  readonly code: string;
  readonly libelleFrancais: string;
  readonly libelleAnglais: string;
  readonly contenu: ContenuSaisi;
}

/** Filtres de la liste des alertes ; une valeur vide n'est pas un filtre. */
export interface FiltresAlertes {
  readonly etat: EtatAlerte | "";
  readonly priorite: string;
  readonly nouvellesDuJour: boolean;
}
