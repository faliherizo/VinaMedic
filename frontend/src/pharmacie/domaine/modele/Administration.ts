import type { Libelles } from "../../../commun/domaine/modele/Libelles";

/**
 * État d'une administration reçue (VM-04, ADR 0042) : une administration n'est jamais réécrite ; une correction de la source
 * la clôt (remplacée ou annulée) et elle reste listée, lisible, avec son état écrit en toutes lettres.
 */
export type EtatAdministration = "EN_VIGUEUR" | "REMPLACEE" | "ANNULEE";

/**
 * Antibiotique administré à l'usager, reçu de la pharmacie (HL7 RAS^O17, EF-25) : molécule du référentiel, quantité et unité,
 * voie (codes des catalogues désignés), instant administré en heure locale de l'établissement et jour (au jour près).
 */
export interface AdministrationPatient {
  readonly id: string;
  readonly antimicrobienCode: string;
  readonly abreviation: string;
  readonly libelles: Libelles;
  readonly quantite: number;
  readonly unite: string;
  readonly voie: string;
  /** Date-heure locale ISO 8601 sans fuseau (ex. 2026-11-27T08:00:00). */
  readonly administreeLe: string;
  readonly jour: string;
  /** Code de fréquence de la source, conservé tel quel ; `null` s'il n'a pas été transmis. */
  readonly frequence: string | null;
  readonly etat: EtatAdministration;
}
