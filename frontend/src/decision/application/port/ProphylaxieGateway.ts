import type { PageDe } from "../../domaine/modele/Decision";
import type { Chirurgie, ConformiteProphylaxie, Periode, SaisieChirurgie, TypeChirurgie } from "../../domaine/modele/Prophylaxie";

/**
 * Antibioprophylaxie chirurgicale (VM-11, EF-28) : types de chirurgie du tenant, cas chirurgicaux d'un usager ou d'une période,
 * saisie et annulation motivée (version lue, ADR 0040), conformité d'une période par règle.
 */
export interface ProphylaxieGateway {
  listerTypesChirurgie(): Promise<readonly TypeChirurgie[]>;
  listerChirurgiesUsager(patient: string, page: number): Promise<PageDe<Chirurgie>>;
  listerChirurgiesPeriode(periode: Periode, page: number): Promise<PageDe<Chirurgie>>;
  /** Version courante d'un cas, relue après une édition concurrente. */
  lireChirurgie(id: string): Promise<Chirurgie>;
  saisirChirurgie(saisie: SaisieChirurgie): Promise<string>;
  annulerChirurgie(id: string, motif: string, version: number): Promise<void>;
  lireConformite(periode: Periode): Promise<ConformiteProphylaxie>;
}
