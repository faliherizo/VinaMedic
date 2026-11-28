/** Contrat VM-14 §3 : les champs facultatifs sont absents du JSON quand ils sont vides. */
export interface OrganismeCumuleDto {
  readonly id: string;
  readonly code?: string | null;
  readonly libelles?: Readonly<Record<string, string>> | null;
  readonly isolats: number;
}

export interface AntimicrobienCumuleDto {
  readonly code: string;
  readonly abreviation?: string | null;
  readonly libelles?: Readonly<Record<string, string>> | null;
  readonly classeAtc?: string | null;
}

export interface CaseCumuleeDto {
  readonly organismeId: string;
  readonly antimicrobien: string;
  readonly testes: number;
  readonly sensibles: number;
  readonly intermediaires: number;
  readonly resistants: number;
  readonly pourcentageSensible?: number | null;
  readonly sousSeuil: boolean;
}

export interface AntibiogrammeCumuleDto {
  readonly du: string;
  readonly au: string;
  readonly seuilMinimal: number;
  readonly versionParametres: number;
  readonly premiersIsolats: number;
  readonly organismes: readonly OrganismeCumuleDto[];
  readonly antimicrobiens: readonly AntimicrobienCumuleDto[];
  readonly cases: readonly CaseCumuleeDto[];
}

export interface ValeurOptionCumulDto {
  readonly id: string;
  readonly code: string;
  readonly libelles?: Readonly<Record<string, string>> | null;
}

export interface OptionsCumulDto {
  readonly installations: readonly { readonly id: string; readonly nom: string }[];
  readonly unites: readonly { readonly id: string; readonly installationId: string; readonly nom: string }[];
  readonly typesSpecimen: readonly ValeurOptionCumulDto[];
  readonly organismes: readonly ValeurOptionCumulDto[];
  readonly antimicrobiens: readonly AntimicrobienCumuleDto[];
  readonly classesAtc: readonly string[];
}

export interface ParametresCumulDto {
  readonly seuilMinimal: number;
  readonly specimensDepistage: readonly string[];
  readonly version: number;
  readonly specimens: readonly ValeurOptionCumulDto[];
}

export interface DefinitionParametresCumulDto {
  readonly seuilMinimal: number;
  readonly specimensDepistage: readonly string[];
}
