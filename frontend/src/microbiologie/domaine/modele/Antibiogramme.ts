import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/** Statut d'une version (table HL7 0123) : ensemble fermé de la norme, jamais une donnée du tenant. */
export type StatutAntibiogramme = "PRELIMINAIRE" | "FINAL" | "CORRIGE" | "RETIRE";

/** Interprétation d'une sensibilité (table HL7 0078 / CLSI) : ensemble fermé de la norme (ADR 0043). */
export type Interpretation = "S" | "I" | "R";

/** Antimicrobien du référentiel (VM-01), libellés résolus à la lecture ; abréviation nulle si le référentiel n'en a pas. */
export interface AntimicrobienTeste {
  readonly code: string;
  readonly abreviation: string | null;
  readonly libelles: Libelles;
}

/** Ligne d'un antibiogramme ; valeur (CMI ou diamètre, telle que reçue), unité et méthode nulles si non transmises. */
export interface Sensibilite {
  readonly antimicrobien: AntimicrobienTeste;
  readonly interpretation: Interpretation;
  readonly valeur: string | null;
  readonly unite: string | null;
  readonly methode: string | null;
}

/** Organisme isolé : valeur du catalogue des organismes du laboratoire ; libellés vides si la valeur a été retirée du tenant. */
export interface OrganismeIsole {
  readonly id: string;
  readonly code: string | null;
  readonly libelles: Libelles;
}

/** Version reçue d'un antibiogramme, jamais modifiée (ajout seul). `preleveLe` : date locale ; `recuLe` : instant. */
export interface VersionAntibiogramme {
  readonly numero: number;
  readonly statut: StatutAntibiogramme;
  readonly organisme: OrganismeIsole;
  readonly typeSpecimenId: string;
  readonly sejourId: string | null;
  readonly preleveLe: string;
  readonly recuLe: string;
  readonly sensibilites: readonly Sensibilite[];
}

/** Antibiogramme d'un isolat d'une culture ; versions par numéro croissant, la dernière est la version courante. */
export interface Antibiogramme {
  readonly id: string;
  readonly resultatId: string;
  readonly identifiantSource: string;
  readonly numeroIsolat: string;
  readonly versions: readonly VersionAntibiogramme[];
}

/** Page servie par l'API (réceptions les plus récentes d'abord). */
export interface PageAntibiogrammes {
  readonly elements: readonly Antibiogramme[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}
