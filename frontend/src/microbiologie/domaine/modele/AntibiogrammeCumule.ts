import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/**
 * Filtres d'un antibiogramme cumulé (VM-14, EF-04) : période obligatoire (dates ISO, bornes incluses) ; chaque autre filtre est
 * facultatif et à valeurs multiples (ET entre filtres, OU entre valeurs d'un filtre). Les noms sont ceux des paramètres de l'API.
 */
export interface FiltresCumul {
  readonly du: string;
  readonly au: string;
  readonly installation: readonly string[];
  readonly unite: readonly string[];
  readonly typeSpecimen: readonly string[];
  readonly organisme: readonly string[];
  readonly antimicrobien: readonly string[];
  readonly classeAtc: readonly string[];
}

/** Nom d'un filtre à valeurs multiples, tel que l'API et l'URL de l'écran le portent. */
export type FiltreMultiple = "installation" | "unite" | "typeSpecimen" | "organisme" | "antimicrobien" | "classeAtc";

/** Formats d'export proposés par l'API (EF-06). */
export type FormatExportCumul = "csv" | "xlsx";

/** Organisme d'une ligne : valeur du catalogue des organismes ; `isolats` = premiers isolats de l'organisme (CLSI M39). */
export interface OrganismeCumule {
  readonly id: string;
  readonly code: string | null;
  readonly libelles: Libelles;
  readonly isolats: number;
}

/** Antimicrobien d'une colonne (référentiel VM-01). */
export interface AntimicrobienCumule {
  readonly code: string;
  readonly abreviation: string | null;
  readonly libelles: Libelles;
  readonly classeAtc: string | null;
}

/**
 * Case organisme × antimicrobien. `pourcentageSensible` est nul quand la case est sous le seuil (R-8) : le % S n'est alors jamais
 * rendu, seul le nombre d'isolats testés l'est.
 */
export interface CaseCumulee {
  readonly organismeId: string;
  readonly antimicrobien: string;
  readonly testes: number;
  readonly sensibles: number;
  readonly intermediaires: number;
  readonly resistants: number;
  readonly pourcentageSensible: number | null;
  readonly sousSeuil: boolean;
}

/** Antibiogramme cumulé calculé à la lecture (ADR 0046) ; une case absente = molécule non testée sur cet organisme. */
export interface AntibiogrammeCumule {
  readonly du: string;
  readonly au: string;
  readonly seuilMinimal: number;
  readonly versionParametres: number;
  readonly premiersIsolats: number;
  readonly organismes: readonly OrganismeCumule[];
  readonly antimicrobiens: readonly AntimicrobienCumule[];
  readonly cases: readonly CaseCumulee[];
}

/** Valeur d'un catalogue proposée à un filtre (type de spécimen, organisme). */
export interface ValeurOptionCumul {
  readonly id: string;
  readonly code: string;
  readonly libelles: Libelles;
}

export interface InstallationOptionCumul {
  readonly id: string;
  readonly nom: string;
}

export interface UniteOptionCumul {
  readonly id: string;
  readonly installationId: string;
  readonly nom: string;
}

/** Valeurs proposées aux filtres, lues sur l'API : aucune liste figée dans le code (ADR 0005). */
export interface OptionsCumul {
  readonly installations: readonly InstallationOptionCumul[];
  readonly unites: readonly UniteOptionCumul[];
  readonly typesSpecimen: readonly ValeurOptionCumul[];
  readonly organismes: readonly ValeurOptionCumul[];
  readonly antimicrobiens: readonly AntimicrobienCumule[];
  readonly classesAtc: readonly string[];
}

/** Paramètres en vigueur (donnée du tenant, versionnée en ajout seul, ADR 0040) et spécimens proposés au choix. */
export interface ParametresCumul {
  readonly seuilMinimal: number;
  readonly specimensDepistage: readonly string[];
  readonly version: number;
  readonly specimens: readonly ValeurOptionCumul[];
}

/** Définition saisie : seuil minimal (1 à 1 000) et types de spécimen de dépistage exclus du calcul (R-3). */
export interface DefinitionParametresCumul {
  readonly seuilMinimal: number;
  readonly specimensDepistage: readonly string[];
}
