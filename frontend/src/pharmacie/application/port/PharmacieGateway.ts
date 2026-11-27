import type {
  Antimicrobien, ChangementSurveillance, DddSaisie, DescriptionSaisie, NouvelAntimicrobien, PageDe,
} from "../../domaine/modele/Antimicrobien";

/** Référentiel des antimicrobiens du tenant (VM-01). */
export interface PharmacieGateway {
  listerAntimicrobiens(page: number): Promise<PageDe<Antimicrobien>>;
  creerAntimicrobien(nouvel: NouvelAntimicrobien): Promise<string>;
  modifierAntimicrobien(id: string, description: DescriptionSaisie): Promise<void>;
  definirDdd(id: string, ddd: DddSaisie): Promise<void>;
  changerSurveillance(id: string, changement: ChangementSurveillance, date: string): Promise<void>;
}
