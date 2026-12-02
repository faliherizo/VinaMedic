import type { DddDto } from "./AntimicrobienDto";

/** Élément de `GET /api/v1/pharmacie/antimicrobiens/{id}/reprises` ; un champ absent vaut `null`. */
export interface RepriseDto {
  readonly nature: "ANNULATION_DDD" | "CORRECTION_DDD" | "ANNULATION_RETRAIT";
  readonly voie?: string | null;
  readonly date: string;
  readonly avant?: DddDto | null;
  readonly apres?: DddDto | null;
  readonly finAvant?: string | null;
  readonly motif: string;
  readonly auteur?: string | null;
  readonly le: string;
}

export interface PageReprisesDto {
  readonly elements: readonly RepriseDto[];
  readonly page: number;
  readonly totalPages: number;
}
