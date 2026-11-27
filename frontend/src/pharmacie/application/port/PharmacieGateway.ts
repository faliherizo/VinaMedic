import type {
  Antimicrobien, ChangementSurveillance, DddSaisie, DescriptionSaisie, DesignationPharmacie, NouvelAntimicrobien, PageDe,
  ParametresPharmacie,
} from "../../domaine/modele/Antimicrobien";
import type { AdministrationPatient } from "../../domaine/modele/Administration";

/**
 * Référentiel des antimicrobiens du tenant et paramètres de la pharmacie (VM-01). Les modifications portent la version lue
 * (édition concurrente, ADR 0040) : une version dépassée est refusée en nommant l'auteur de la version courante. Administrations
 * d'antibiotiques reçues de la pharmacie, par usager (VM-04).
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
  /** Désigne (ou retire, `null`) le catalogue des médicaments de la source, rôle `pharmacie.medicament` du référentiel (VM-04). */
  designerCatalogueMedicaments(catalogueId: string | null): Promise<void>;
  /** Une page des administrations de l'usager, de la plus récente à la plus ancienne (VM-04, EF-25). */
  listerAdministrations(patient: string, page: number): Promise<PageDe<AdministrationPatient>>;
}
