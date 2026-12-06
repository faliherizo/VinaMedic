export interface EntreeJournalAccesDto {
  readonly rang?: number | null;
  readonly horodatage: string;
  readonly nature: string;
  readonly sujet: string;
  readonly methode: string;
  readonly origine: string;
  readonly detail: string;
  readonly precedente?: string | null;
  readonly empreinte?: string | null;
}

export interface PageJournalAccesDto {
  readonly elements: readonly EntreeJournalAccesDto[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export interface VerificationJournalAccesDto {
  readonly estIntegre: boolean;
  readonly maillons: number;
  readonly premierRangAltere?: number | null;
}
