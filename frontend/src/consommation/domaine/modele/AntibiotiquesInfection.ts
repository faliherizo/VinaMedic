import type { MoleculeConsommation } from "./Consommation";

/** Fenêtres autour d'un épisode infectieux (EF-26) : date choisie par l'utilisateur, durées de 1 à 365 jours. */
export interface FenetreInfection {
  readonly episodeLe: string;
  readonly joursAvant: number;
  readonly joursPendant: number;
}

/** Une molécule reçue dans la fenêtre ; `ddd` nul si aucune de ses administrations n'est calculable. */
export interface MoleculeFenetre {
  readonly molecule: MoleculeConsommation;
  readonly jours: number;
  readonly administrations: number;
  readonly ddd: number | null;
  readonly administrationsSansDdd: number;
  readonly premierJour: string;
  readonly dernierJour: string;
  readonly voies: readonly string[];
}

/** Fenêtre « avant » ou « pendant » : période (jours inclus), LOT et molécules reçues. */
export interface FenetreAntibiotiques {
  readonly du: string;
  readonly au: string;
  readonly lot: number;
  readonly molecules: readonly MoleculeFenetre[];
}

export interface AntibiotiquesInfection {
  readonly episodeLe: string;
  readonly joursAvant: number;
  readonly joursPendant: number;
  readonly avant: FenetreAntibiotiques;
  readonly pendant: FenetreAntibiotiques;
}
