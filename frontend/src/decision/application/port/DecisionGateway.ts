import type {
  Alerte, ContenuSaisi, FiltresAlertes, NouvelleRegle, OptionsFiltresAlertes, PageDe, Priorite, RegleDepistage, Strategie,
} from "../../domaine/modele/Decision";
import type { ProphylaxieGateway } from "./ProphylaxieGateway";

/**
 * Dépistage (VM-10) : alertes du tenant et leur traitement, règles de dépistage versionnées. Toute écriture sur une alerte ou une
 * règle existante porte la version lue (édition concurrente, ADR 0040) : dépassée, elle est refusée en nommant l'auteur.
 * L'antibioprophylaxie chirurgicale (VM-11) en est une partie étroite, déclarée à part.
 */
export interface DecisionGateway extends ProphylaxieGateway {
  listerAlertes(filtres: FiltresAlertes, page: number): Promise<PageDe<Alerte>>;
  /** Choix des filtres des alertes : unités du tenant et codes des règles (VM-26). */
  lireOptionsFiltresAlertes(): Promise<OptionsFiltresAlertes>;
  /** Version courante d'une alerte, relue après une édition concurrente. */
  lireAlerte(id: string): Promise<Alerte>;
  /** Version courante d'une règle, relue après une édition concurrente. */
  lireRegle(id: string): Promise<RegleDepistage>;
  listerPriorites(): Promise<readonly Priorite[]>;
  marquerVue(alerte: string, version: number): Promise<void>;
  reporter(alerte: string, jusquAu: string, version: number): Promise<void>;
  declarerImpertinente(alerte: string, motif: string, version: number): Promise<void>;
  listerStrategies(): Promise<readonly Strategie[]>;
  listerRegles(page: number): Promise<PageDe<RegleDepistage>>;
  creerRegle(nouvelle: NouvelleRegle): Promise<string>;
  redigerVersion(regle: string, contenu: ContenuSaisi, version: number): Promise<void>;
  approuverVersion(regle: string, numero: number, version: number): Promise<void>;
  refuserVersion(regle: string, numero: number, motif: string, version: number): Promise<void>;
}
