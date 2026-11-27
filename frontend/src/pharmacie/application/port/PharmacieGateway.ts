import type {
  Antimicrobien, ChangementSurveillance, DddSaisie, DescriptionSaisie, DesignationPharmacie, NouvelAntimicrobien, PageDe,
  ParametresPharmacie,
} from "../../domaine/modele/Antimicrobien";

/** Référentiel des antimicrobiens du tenant et paramètres de la pharmacie (VM-01). */
export interface PharmacieGateway {
  listerAntimicrobiens(page: number): Promise<PageDe<Antimicrobien>>;
  creerAntimicrobien(nouvel: NouvelAntimicrobien): Promise<string>;
  modifierAntimicrobien(id: string, description: DescriptionSaisie): Promise<void>;
  definirDdd(id: string, ddd: DddSaisie): Promise<void>;
  changerSurveillance(id: string, changement: ChangementSurveillance, date: string): Promise<void>;
  lireParametres(): Promise<ParametresPharmacie>;
  designerParametres(designation: DesignationPharmacie): Promise<void>;
}
