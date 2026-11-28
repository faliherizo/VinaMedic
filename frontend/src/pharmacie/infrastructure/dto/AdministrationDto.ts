/** Élément de `GET /api/v1/patients/{id}/administrations` (VM-04, `AdministrationPatientReponse`). */
export interface AdministrationPatientDto {
  readonly id: string;
  readonly antimicrobienId: string;
  readonly antimicrobienCode: string;
  readonly abreviation: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly quantite: number;
  readonly unite: string;
  readonly voie: string;
  readonly administreeLe: string;
  readonly jour: string;
  readonly frequence?: string | null;
  readonly ordonnanceSource?: string | null;
  readonly identifiantSource: string;
  readonly sejourId?: string | null;
  readonly etat: "EN_VIGUEUR" | "REMPLACEE" | "ANNULEE";
  readonly recueLe: string;
}

/** Forme commune des collections paginées de l'API : `{elements, page, taille, total, totalPages}`. */
export interface PageAdministrationsDto {
  readonly elements: readonly AdministrationPatientDto[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}
