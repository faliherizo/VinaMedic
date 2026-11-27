import type {
  Antimicrobien, ChangementSurveillance, DddSaisie, DescriptionSaisie, DesignationPharmacie, NouvelAntimicrobien, PageDe,
  ParametresPharmacie,
} from "../../domaine/modele/Antimicrobien";

/**
 * Référentiel des antimicrobiens du tenant et paramètres de la pharmacie (VM-01). Les modifications portent la version lue
 * (édition concurrente, ADR 0040) : une version dépassée est refusée en nommant l'auteur de la version courante.
 */
export interface PharmacieGateway {
  listerAntimicrobiens(page: number): Promise<PageDe<Antimicrobien>>;
  lireAntimicrobien(id: string): Promise<Antimicrobien>;
  creerAntimicrobien(nouvel: NouvelAntimicrobien): Promise<string>;
  modifierAntimicrobien(id: string, description: DescriptionSaisie, version: number): Promise<void>;
  definirDdd(id: string, ddd: DddSaisie): Promise<void>;
  changerSurveillance(id: string, changement: ChangementSurveillance, date: string): Promise<void>;
  lireParametres(): Promise<ParametresPharmacie>;
  designerParametres(designation: DesignationPharmacie, version: number): Promise<void>;
}
