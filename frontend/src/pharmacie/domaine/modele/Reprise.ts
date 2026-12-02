import type { Ddd } from "./Antimicrobien";

/** Les trois reprises permises du référentiel (ADR 0057) ; aucune autre réécriture de l'historique n'existe. */
export type NatureReprise = "ANNULATION_DDD" | "CORRECTION_DDD" | "ANNULATION_RETRAIT";

/**
 * Reprise proposée pour un antimicrobien, d'après l'état rendu par le serveur : la DDD visée (annulation, correction) ou la fin
 * programmée de la dernière période (annulation du retrait).
 */
export type RepriseProposee =
  | { readonly nature: "ANNULATION_DDD" | "CORRECTION_DDD"; readonly ddd: Ddd }
  | { readonly nature: "ANNULATION_RETRAIT"; readonly fin: string };

/** Saisie d'une reprise : la proposition retenue, le motif et, pour une correction, la quantité et l'unité corrigées. */
export interface RepriseSaisie {
  readonly proposee: RepriseProposee;
  readonly motif: string;
  readonly quantite: string;
  readonly unite: string;
}

/** Entrée du journal des reprises (VM-01-R) : ce qui a été repris, l'avant et l'après, pourquoi, par qui et quand. */
export interface Reprise {
  readonly nature: NatureReprise;
  readonly voie: string | null;
  readonly date: string;
  readonly avant: Ddd | null;
  readonly apres: Ddd | null;
  readonly finAvant: string | null;
  readonly motif: string;
  /** Nom affiché de l'auteur ; `null` si aucun compte du tenant ne porte plus ce sujet. */
  readonly auteur: string | null;
  readonly le: string;
}
