import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { PharmacieGateway } from "../../application/port/PharmacieGateway";
import type {
  Antimicrobien, ChangementSurveillance, DddSaisie, DescriptionSaisie, NouvelAntimicrobien, PageDe,
} from "../../domaine/modele/Antimicrobien";
import type { AntimicrobienCreeDto, PageAntimicrobiensDto } from "../dto/AntimicrobienDto";
import {
  versDemandeAntimicrobien, versDemandeDate, versDemandeDdd, versDemandeDescription, versPage,
} from "../mappeur/mappeurPharmacie";

const ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
const SUFFIXES_SURVEILLANCE: Readonly<Record<ChangementSurveillance, string>> = {
  placement: "surveillance", retrait: "surveillance/retrait",
};

function chemin(id: string, suite?: string): string {
  const base = `${ANTIMICROBIENS}/${encodeURIComponent(id)}`;
  return suite === undefined ? base : `${base}/${suite}`;
}

export class PharmacieGatewayHttp implements PharmacieGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerAntimicrobiens(page: number): Promise<PageDe<Antimicrobien>> {
    return versPage(await this.http.lire<PageAntimicrobiensDto>(
      `${ANTIMICROBIENS}?page=${String(page)}&taille=${String(TAILLE_PAGE)}`));
  }

  async creerAntimicrobien(nouvel: NouvelAntimicrobien): Promise<string> {
    return (await this.http.envoyer<AntimicrobienCreeDto>(ANTIMICROBIENS, versDemandeAntimicrobien(nouvel))).id;
  }

  async modifierAntimicrobien(id: string, description: DescriptionSaisie): Promise<void> {
    await this.http.remplacer<unknown>(chemin(id), versDemandeDescription(description));
  }

  async definirDdd(id: string, ddd: DddSaisie): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, "ddd"), versDemandeDdd(ddd));
  }

  async changerSurveillance(id: string, changement: ChangementSurveillance, date: string): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, SUFFIXES_SURVEILLANCE[changement]), versDemandeDate(date));
  }
}
