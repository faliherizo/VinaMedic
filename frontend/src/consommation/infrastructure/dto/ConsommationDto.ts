/**
 * Contrat VM-07 §5 (`calculerConsommation`, `lireDimensionsConsommation`, `lireAntibiotiquesInfection`) : les champs facultatifs
 * sont absents du JSON quand ils sont vides. Un décimal (DDD, taux) peut être rendu en nombre ou en texte (BigDecimal sérialisé).
 */
export type DecimalDto = number | string;

export type AxeDto = "INSTALLATION" | "UNITE" | "MOLECULE" | "CLASSE_ATC" | "VOIE" | "MEDECIN";

export interface MedecinConsommationDto {
  readonly identifiant: string;
  readonly nom?: string | null;
}

export interface LieuConsommationDto {
  readonly id: string;
  readonly code?: string | null;
  readonly nom?: string | null;
}

export interface MoleculeConsommationDto {
  readonly code: string;
  readonly abreviation?: string | null;
  readonly libelles?: Readonly<Record<string, string>> | null;
  readonly classeAtc?: string | null;
}

export interface IndicateursConsommationDto {
  readonly ddd: DecimalDto;
  readonly dot: number;
  readonly lot: number;
  readonly dddPour1000?: DecimalDto | null;
  readonly dotPour1000?: DecimalDto | null;
  readonly lotPour1000?: DecimalDto | null;
  readonly administrations: number;
  readonly administrationsSansDdd: number;
}

export interface LigneConsommationDto {
  readonly installation?: LieuConsommationDto | null;
  readonly unite?: LieuConsommationDto | null;
  readonly molecule?: MoleculeConsommationDto | null;
  readonly classeAtc?: string | null;
  readonly voie?: string | null;
  readonly medecin?: MedecinConsommationDto | null;
  readonly joursPresence: number;
  readonly indicateurs: IndicateursConsommationDto;
}

export interface NonCalculableDto {
  readonly motif: "DDD_ABSENTE" | "UNITE_NON_CONVERTIBLE" | "SEJOUR_INCONNU" | "HORS_SEJOUR_NON_ATTRIBUABLE";
  readonly administrations: number;
  readonly molecules: readonly string[];
}

export interface PageLignesConsommationDto {
  readonly elements: readonly LigneConsommationDto[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface ConsommationDto {
  readonly du: string;
  readonly au: string;
  readonly regrouperPar: readonly AxeDto[];
  readonly joursPresence: number;
  readonly total: IndicateursConsommationDto;
  readonly lignes: PageLignesConsommationDto;
  readonly nonCalculables: readonly NonCalculableDto[];
}

export interface InstallationDimensionDto {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly unites: readonly LieuConsommationDto[];
}

export interface DimensionsConsommationDto {
  readonly installations: readonly InstallationDimensionDto[];
  readonly molecules: readonly MoleculeConsommationDto[];
  readonly classesAtc: readonly string[];
  readonly voies: readonly string[];
}

export interface MoleculeFenetreDto {
  readonly molecule: MoleculeConsommationDto;
  readonly jours: number;
  readonly administrations: number;
  readonly ddd?: DecimalDto | null;
  readonly administrationsSansDdd: number;
  readonly premierJour: string;
  readonly dernierJour: string;
  readonly voies: readonly string[];
}

export interface FenetreAntibiotiquesDto {
  readonly du: string;
  readonly au: string;
  readonly lot: number;
  readonly molecules: readonly MoleculeFenetreDto[];
}

export interface AntibiotiquesInfectionDto {
  readonly episodeLe: string;
  readonly joursAvant: number;
  readonly joursPendant: number;
  readonly avant: FenetreAntibiotiquesDto;
  readonly pendant: FenetreAntibiotiquesDto;
}
