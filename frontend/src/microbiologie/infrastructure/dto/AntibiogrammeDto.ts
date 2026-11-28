/** Contrat `listerAntibiogrammesPatient` (VM-05 §5) : les champs facultatifs sont absents du JSON quand ils sont vides. */
export interface AntimicrobienTesteDto {
  readonly code: string;
  readonly abreviation?: string | null;
  readonly libelles: Readonly<Record<string, string>>;
}

export interface SensibiliteDto {
  readonly antimicrobien: AntimicrobienTesteDto;
  readonly interpretation: "S" | "I" | "R";
  readonly valeur?: string | null;
  readonly unite?: string | null;
  readonly methode?: string | null;
}

export interface OrganismeAntibiogrammeDto {
  readonly id: string;
  readonly code?: string | null;
  readonly libelles?: Readonly<Record<string, string>> | null;
}

export interface VersionAntibiogrammeDto {
  readonly numero: number;
  readonly statut: "PRELIMINAIRE" | "FINAL" | "CORRIGE" | "RETIRE";
  readonly organisme: OrganismeAntibiogrammeDto;
  readonly typeSpecimenId: string;
  readonly sejourId?: string | null;
  readonly preleveLe: string;
  readonly recuLe: string;
  readonly sensibilites: readonly SensibiliteDto[];
}

export interface AntibiogrammeDto {
  readonly id: string;
  readonly resultatId: string;
  readonly identifiantSource: string;
  readonly numeroIsolat: string;
  readonly versions: readonly VersionAntibiogrammeDto[];
}

export interface PageAntibiogrammesDto {
  readonly elements: readonly AntibiogrammeDto[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}
