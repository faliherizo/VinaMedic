import type {
  AlerteATraiter, CataloguesIntervention, CorrectionSaisie, FiltresInterventions, Intervention, InterventionDetaillee,
  NouvelleIntervention, PageDe, SuiviSaisi, UniteFiltre,
} from "../../domaine/modele/Intervention";

/**
 * Interventions (VM-12, EF-13) : liste, lecture avec l'historique, consignation (qui clôt l'alerte à laquelle elle répond),
 * suivi daté et correction motivée. Suivi et correction portent la version lue de l'intervention, la consignation en réponse à
 * une alerte la version lue de l'alerte (ADR 0040) : dépassée, l'écriture est refusée en nommant l'auteur.
 */
export interface InterventionGateway {
  listerInterventions(filtres: FiltresInterventions, page: number): Promise<PageDe<Intervention>>;
  lireIntervention(id: string): Promise<InterventionDetaillee>;
  listerCatalogues(): Promise<CataloguesIntervention>;
  /** Unités du tenant proposées au filtre de la liste (VM-26). */
  listerUnitesFiltre(): Promise<readonly UniteFiltre[]>;
  /** Alerte du dépistage à laquelle l'intervention répond (règle, motif, version courante). */
  lireAlerte(id: string): Promise<AlerteATraiter>;
  consigner(nouvelle: NouvelleIntervention): Promise<string>;
  suivre(intervention: string, suivi: SuiviSaisi, version: number): Promise<void>;
  corriger(intervention: string, correction: CorrectionSaisie, version: number): Promise<void>;
}
