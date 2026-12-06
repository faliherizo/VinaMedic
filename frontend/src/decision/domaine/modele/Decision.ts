import type { Libelles } from "../../../commun/domaine/modele/Libelles";
import type { LieuUsager } from "../../../commun/domaine/modele/LieuUsager";

/** Page d'une liste paginée côté serveur. */
export interface PageDe<T> {
  readonly elements: readonly T[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export type EtatAlerte = "NOUVELLE" | "VUE" | "REPORTEE" | "TRAITEE" | "IMPERTINENTE";

/**
 * Alerte (EF-11) : usager, règle, priorité (code, rang), état, motif (code et arguments), suggestion de la règle, version (ETag) ;
 * lieu où l'usager séjourne aujourd'hui (VM-27, `null` : sans séjour en cours ou hors de la portée de l'utilisateur).
 */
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
  readonly lieu: LieuUsager | null;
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

/**
 * Filtres combinés de la liste des alertes (EF-04, VM-26) : filtres en ET, valeurs d'un même filtre en OU ; un filtre vide ne
 * restreint rien. L'unité est celle où l'usager séjourne aujourd'hui (ADR 0065). `patientId` (vide : tous) restreint la liste aux
 * alertes d'un usager, ouverte depuis sa fiche (VM-27).
 */
export interface FiltresAlertes {
  readonly patientId: string;
  readonly etats: readonly EtatAlerte[];
  readonly priorites: readonly string[];
  readonly regles: readonly string[];
  readonly unites: readonly string[];
  readonly nouvellesDuJour: boolean;
}

/** Unité proposée à un filtre, avec son installation (deux unités peuvent porter le même nom). */
export interface UniteFiltre {
  readonly id: string;
  readonly nom: string;
  readonly installationNom: string;
}

/** Choix proposés aux filtres des alertes : unités du tenant, codes des règles de dépistage. */
export interface OptionsFiltresAlertes {
  readonly unites: readonly UniteFiltre[];
  readonly regles: readonly { readonly code: string; readonly libelles: Libelles }[];
}
