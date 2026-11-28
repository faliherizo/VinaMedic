import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { DecisionGateway } from "../../application/port/DecisionGateway";
import type {
  Alerte, ContenuSaisi, FiltresAlertes, NouvelleRegle, PageDe, Priorite, RegleDepistage, Strategie,
} from "../../domaine/modele/Decision";
import type { AlerteDto, PageDto, PrioriteDto, RegleCreeeDto, RegleDto, StrategieDto } from "../dto/DecisionDto";
import {
  versAlerte, versDemandeVersion, versPage, versPriorite, versRegle, versRequeteAlertes, versStrategie, versTextes,
} from "../mappeur/mappeurDecision";

const BASE = "/api/v1/decision";
const ALERTES = `${BASE}/alertes`;
const REGLES = `${BASE}/regles`;

function alerte(id: string, action: string): string {
  return `${ALERTES}/${encodeURIComponent(id)}/${action}`;
}

function versionDe(regle: string, numero: number, decision: string): string {
  return `${REGLES}/${encodeURIComponent(regle)}/versions/${String(numero)}/${decision}`;
}

export class DecisionGatewayHttp implements DecisionGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerAlertes(filtres: FiltresAlertes, page: number): Promise<PageDe<Alerte>> {
    return versPage(await this.http.lire<PageDto<AlerteDto>>(`${ALERTES}?${versRequeteAlertes(filtres, page, TAILLE_PAGE)}`), versAlerte);
  }

  async lireAlerte(id: string): Promise<Alerte> {
    return versAlerte(await this.http.lire<AlerteDto>(`${ALERTES}/${encodeURIComponent(id)}`));
  }

  async lireRegle(id: string): Promise<RegleDepistage> {
    return versRegle(await this.http.lire<RegleDto>(`${REGLES}/${encodeURIComponent(id)}`));
  }

  async listerPriorites(): Promise<readonly Priorite[]> {
    return (await this.http.lire<readonly PrioriteDto[]>(`${BASE}/priorites`)).map(versPriorite);
  }

  async marquerVue(id: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(alerte(id, "vue"), {}, version);
  }

  async reporter(id: string, jusquAu: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(alerte(id, "report"), { jusquAu: jusquAu === "" ? null : jusquAu }, version);
  }

  async declarerImpertinente(id: string, motif: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(alerte(id, "impertinence"), { motif }, version);
  }

  async listerStrategies(): Promise<readonly Strategie[]> {
    return (await this.http.lire<readonly StrategieDto[]>(`${BASE}/strategies`)).map(versStrategie);
  }

  async listerRegles(page: number): Promise<PageDe<RegleDepistage>> {
    return versPage(await this.http.lire<PageDto<RegleDto>>(`${REGLES}?page=${String(page)}&taille=${String(TAILLE_PAGE)}`),
      versRegle);
  }

  async creerRegle(nouvelle: NouvelleRegle): Promise<string> {
    return (await this.http.envoyer<RegleCreeeDto>(REGLES, { code: nouvelle.code.trim(),
      libelles: versTextes(nouvelle.libelleFrancais, nouvelle.libelleAnglais), ...versDemandeVersion(nouvelle.contenu) })).id;
  }

  async redigerVersion(regle: string, contenu: ContenuSaisi, version: number): Promise<void> {
    await this.http.envoyer<unknown>(`${REGLES}/${encodeURIComponent(regle)}/versions`, versDemandeVersion(contenu), version);
  }

  async approuverVersion(regle: string, numero: number, version: number): Promise<void> {
    await this.http.envoyer<unknown>(versionDe(regle, numero, "approbation"), {}, version);
  }

  async refuserVersion(regle: string, numero: number, motif: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(versionDe(regle, numero, "refus"), { motif }, version);
  }
}
