import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Axes de ventilation du calcul (VM-07 §5) : ensemble fermé défini par le code, jamais une donnée du tenant (ADR 0005). */
export type AxeRegroupement = "INSTALLATION" | "UNITE" | "MOLECULE" | "CLASSE_ATC" | "VOIE" | "MEDECIN";

/** Motifs d'une administration non calculable (VM-07 §1) : ensemble fermé du calcul. */
export type MotifNonCalculable = "DDD_ABSENTE" | "UNITE_NON_CONVERTIBLE" | "SEJOUR_INCONNU" | "HORS_SEJOUR_NON_ATTRIBUABLE";

/**
 * Filtres combinés de l'écran (EF-04), portés par l'URL : en ET entre eux, en OU entre les valeurs d'un même filtre. Dates ISO
 * (jours inclus), identifiants d'installation et d'unité, codes d'antimicrobien, préfixes ATC, codes de voie, identifiants de
 * médecin prescripteur (VM-18, EF-07).
 */
export interface FiltresConsommation {
  readonly du: string;
  readonly au: string;
  readonly installations: readonly string[];
  readonly unites: readonly string[];
  readonly molecules: readonly string[];
  readonly classesAtc: readonly string[];
  readonly voies: readonly string[];
  readonly medecins: readonly string[];
  readonly regrouperPar: readonly AxeRegroupement[];
  readonly page: number;
}

/** Installation ou unité d'une ligne ; code et nom nuls si le lieu a été retiré de l'organisation. */
export interface LieuConsommation {
  readonly id: string;
  readonly code: string | null;
  readonly nom: string | null;
}

/** Molécule du référentiel (VM-01), libellés par langue. */
export interface MoleculeConsommation {
  readonly code: string;
  readonly abreviation: string | null;
  readonly libelles: Libelles;
  readonly classeAtc: string | null;
}

/** Médecin prescripteur transmis par la pharmacie (ORC-12) : identifiant chez la source, nom s'il a été transmis. */
export interface MedecinConsommation {
  readonly identifiant: string;
  readonly nom: string | null;
}

/** Numérateurs et indicateurs pour 1 000 jours-présence ; un indicateur est nul quand le dénominateur l'est. */
export interface IndicateursConsommation {
  readonly ddd: number;
  readonly dot: number;
  readonly lot: number;
  readonly dddPour1000: number | null;
  readonly dotPour1000: number | null;
  readonly lotPour1000: number | null;
  readonly administrations: number;
  readonly administrationsSansDdd: number;
}

/** Ligne ventilée : seules les dimensions demandées sont renseignées. */
export interface LigneConsommation {
  readonly installation: LieuConsommation | null;
  readonly unite: LieuConsommation | null;
  readonly molecule: MoleculeConsommation | null;
  readonly classeAtc: string | null;
  readonly voie: string | null;
  readonly medecin: MedecinConsommation | null;
  readonly joursPresence: number;
  readonly indicateurs: IndicateursConsommation;
}

/** Administrations comptées à part, jamais ignorées en silence (CA-4). */
export interface NonCalculable {
  readonly motif: MotifNonCalculable;
  readonly administrations: number;
  readonly molecules: readonly string[];
}

export interface PageLignesConsommation {
  readonly elements: readonly LigneConsommation[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

/** Consommation d'une population et d'une période : total, lignes paginées, administrations non calculables. */
export interface Consommation {
  readonly du: string;
  readonly au: string;
  readonly regrouperPar: readonly AxeRegroupement[];
  readonly joursPresence: number;
  readonly total: IndicateursConsommation;
  readonly lignes: PageLignesConsommation;
  readonly nonCalculables: readonly NonCalculable[];
}

export interface InstallationDimension {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
  readonly unites: readonly LieuConsommation[];
}

/** Valeurs proposées aux filtres. */
export interface DimensionsConsommation {
  readonly installations: readonly InstallationDimension[];
  readonly molecules: readonly MoleculeConsommation[];
  readonly classesAtc: readonly string[];
  readonly voies: readonly string[];
}
