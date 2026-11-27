/** Catalogue du tenant proposé à la désignation (aucun nom n'est figé, ADR 0005). */
export interface CatalogueDisponible {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

/** Paramètres du laboratoire du tenant (ST-01 bis, règles 1 et 2) ; `null` : aucun catalogue désigné. */
export interface ParametresLaboratoire {
  readonly catalogueSpecimensId: string | null;
  readonly catalogueOrganismesId: string | null;
  readonly codesObservationOrganisme: readonly string[];
  readonly catalogues: readonly CatalogueDisponible[];
}

export type DesignationLaboratoire = Omit<ParametresLaboratoire, "catalogues">;
