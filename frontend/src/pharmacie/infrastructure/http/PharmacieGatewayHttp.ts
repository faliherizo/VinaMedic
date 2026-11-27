import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { PharmacieGateway } from "../../application/port/PharmacieGateway";
import type {
  Antimicrobien, ChangementSurveillance, DddSaisie, DescriptionSaisie, DesignationPharmacie, NouvelAntimicrobien, PageDe,
  ParametresPharmacie,
} from "../../domaine/modele/Antimicrobien";
import type {
  AntimicrobienCreeDto, AntimicrobienDto, PageAntimicrobiensDto, ParametresPharmacieDto,
} from "../dto/AntimicrobienDto";
import {
  versAntimicrobien, versDemandeAntimicrobien, versDemandeDate, versDemandeDdd, versDemandeDescription, versDemandeDesignation,
  versPage, versParametres,
} from "../mappeur/mappeurPharmacie";

const ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
const PARAMETRES = "/api/v1/pharmacie/parametres";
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

  async lireAntimicrobien(id: string): Promise<Antimicrobien> {
    return versAntimicrobien(await this.http.lire<AntimicrobienDto>(chemin(id)));
  }

  async creerAntimicrobien(nouvel: NouvelAntimicrobien): Promise<string> {
    return (await this.http.envoyer<AntimicrobienCreeDto>(ANTIMICROBIENS, versDemandeAntimicrobien(nouvel))).id;
  }

  async modifierAntimicrobien(id: string, description: DescriptionSaisie, version: number): Promise<void> {
    await this.http.remplacer<unknown>(chemin(id), versDemandeDescription(description), version);
  }

  async definirDdd(id: string, ddd: DddSaisie): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, "ddd"), versDemandeDdd(ddd));
  }

  async changerSurveillance(id: string, changement: ChangementSurveillance, date: string): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, SUFFIXES_SURVEILLANCE[changement]), versDemandeDate(date));
  }

  async lireParametres(): Promise<ParametresPharmacie> {
    return versParametres(await this.http.lire<ParametresPharmacieDto>(PARAMETRES));
  }

  async designerParametres(designation: DesignationPharmacie, version: number): Promise<void> {
    await this.http.remplacer<unknown>(PARAMETRES, versDemandeDesignation(designation), version);
  }
}
