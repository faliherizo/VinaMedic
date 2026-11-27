export interface CatalogueLaboratoireDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

/** Réponse de `GET /api/v1/laboratoire/parametres` ; un catalogue non désigné est absent ou `null`. */
export interface ParametresLaboratoireDto {
  readonly catalogueSpecimensId?: string | null;
  readonly catalogueOrganismesId?: string | null;
  readonly codesObservationOrganisme: readonly string[];
  readonly catalogues: readonly CatalogueLaboratoireDto[];
}

/** Corps de `POST /api/v1/laboratoire/parametres` ; un catalogue absent retire sa désignation. */
export interface DesignationLaboratoireDto {
  readonly catalogueSpecimensId?: string;
  readonly catalogueOrganismesId?: string;
  readonly codesObservationOrganisme: readonly string[];
}
