export interface DddDto {
  readonly voie: string;
  readonly quantite: number;
  readonly unite: string;
  readonly effetDu: string;
}

/** Période de surveillance ; `fin` absente ou `null` tant qu'elle est en cours. */
export interface PeriodeSurveillanceDto {
  readonly debut: string;
  readonly fin?: string | null;
}

/** Élément de `GET /api/v1/pharmacie/antimicrobiens`. */
export interface AntimicrobienDto {
  readonly id: string;
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
  readonly abreviation: string;
  readonly codeAtc: string;
  readonly classeAtc: string;
  readonly estSousSurveillance: boolean;
  readonly dddEnVigueur: readonly DddDto[];
  readonly historiqueDdd: readonly DddDto[];
  readonly surveillances: readonly PeriodeSurveillanceDto[];
}

/** Forme commune des collections paginées de l'API : `{elements, page, taille, total, totalPages}`. */
export interface PageAntimicrobiensDto {
  readonly elements: readonly AntimicrobienDto[];
  readonly page: number;
  readonly taille: number;
  readonly total: number;
  readonly totalPages: number;
}

export interface AntimicrobienCreeDto {
  readonly id: string;
}
