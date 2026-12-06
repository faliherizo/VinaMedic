import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { InterventionGateway } from "../../application/port/InterventionGateway";
import type {
  AlerteATraiter, CataloguesIntervention, CorrectionSaisie, FiltresInterventions, Intervention, InterventionDetaillee,
  NouvelleIntervention, PageDe, SuiviSaisi, UniteFiltre,
} from "../../domaine/modele/Intervention";
import type {
  AlerteATraiterDto, CataloguesInterventionDto, InterventionConsigneeDto, InterventionDto, OptionsFiltresInterventionsDto,
  PageInterventionsDto,
} from "../dto/InterventionDto";
import {
  versAlerte, versCatalogues, versDemandeConsignation, versDemandeCorrection, versDemandeSuivi, versInterventionDetaillee, versPage,
  versRequeteInterventions, versUnitesFiltre,
} from "../mappeur/mappeurIntervention";

const BASE = "/api/v1/intervention";
const INTERVENTIONS = `${BASE}/interventions`;
const ALERTES = "/api/v1/decision/alertes";

function action(intervention: string, nom: string): string {
  return `${INTERVENTIONS}/${encodeURIComponent(intervention)}/${nom}`;
}

export class InterventionGatewayHttp implements InterventionGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerInterventions(filtres: FiltresInterventions, page: number): Promise<PageDe<Intervention>> {
    return versPage(await this.http.lire<PageInterventionsDto>(`${INTERVENTIONS}?${versRequeteInterventions(filtres, page, TAILLE_PAGE)}`));
  }

  async listerUnitesFiltre(): Promise<readonly UniteFiltre[]> {
    return versUnitesFiltre(await this.http.lire<OptionsFiltresInterventionsDto>(`${INTERVENTIONS}/options`));
  }

  async lireIntervention(id: string): Promise<InterventionDetaillee> {
    return versInterventionDetaillee(await this.http.lire<InterventionDto>(`${INTERVENTIONS}/${encodeURIComponent(id)}`));
  }

  async listerCatalogues(): Promise<CataloguesIntervention> {
    return versCatalogues(await this.http.lire<CataloguesInterventionDto>(`${BASE}/catalogues`));
  }

  async lireAlerte(id: string): Promise<AlerteATraiter> {
    return versAlerte(await this.http.lire<AlerteATraiterDto>(`${ALERTES}/${encodeURIComponent(id)}`));
  }

  /** En réponse à une alerte, la version lue de l'alerte part en `If-Match` (séquence S2) ; sans alerte, aucune version. */
  async consigner(nouvelle: NouvelleIntervention): Promise<string> {
    return (await this.http.envoyer<InterventionConsigneeDto>(INTERVENTIONS, versDemandeConsignation(nouvelle),
      nouvelle.alerte?.version)).id;
  }

  async suivre(intervention: string, suivi: SuiviSaisi, version: number): Promise<void> {
    await this.http.envoyer<unknown>(action(intervention, "suivis"), versDemandeSuivi(suivi), version);
  }

  async corriger(intervention: string, correction: CorrectionSaisie, version: number): Promise<void> {
    await this.http.envoyer<unknown>(action(intervention, "corrections"), versDemandeCorrection(correction), version);
  }
}
