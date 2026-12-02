import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { PharmacieGateway } from "../../application/port/PharmacieGateway";
import type {
  Antimicrobien, ChangementSurveillance, DddSaisie, DescriptionSaisie, DesignationPharmacie, NouvelAntimicrobien, PageDe,
  ParametresPharmacie,
} from "../../domaine/modele/Antimicrobien";
import type { AdministrationPatient } from "../../domaine/modele/Administration";
import type { PageAdministrationsDto } from "../dto/AdministrationDto";
import type {
  AntimicrobienCreeDto, AntimicrobienDto, PageAntimicrobiensDto, ParametresPharmacieDto,
} from "../dto/AntimicrobienDto";
import {
  versAntimicrobien, versDemandeAntimicrobien, versDemandeDate, versDemandeDdd, versDemandeDescription, versDemandeDesignation,
  versPage, versParametres,
} from "../mappeur/mappeurPharmacie";
import { versPageAdministrations } from "../mappeur/mappeurAdministrations";
import { suffixeReprise, versDemandeReprise, versPageReprises } from "../mappeur/mappeurReprise";
import type { PageReprisesDto } from "../dto/RepriseDto";
import type { Reprise, RepriseSaisie } from "../../domaine/modele/Reprise";

const ANTIMICROBIENS = "/api/v1/pharmacie/antimicrobiens";
const PARAMETRES = "/api/v1/pharmacie/parametres";
const DESIGNATIONS = "/api/v1/referentiels/designations";
/** Rôle du référentiel dont le catalogue traduit les codes médicament de la source en antimicrobiens (ADR 0042). */
const ROLE_MEDICAMENT = "pharmacie.medicament";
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

  async reprendre(id: string, saisie: RepriseSaisie, version: number): Promise<void> {
    await this.http.envoyer<unknown>(chemin(id, suffixeReprise(saisie)), versDemandeReprise(saisie), version);
  }

  async listerReprises(id: string, page: number): Promise<PageDe<Reprise>> {
    return versPageReprises(await this.http.lire<PageReprisesDto>(
      `${chemin(id, "reprises")}?page=${String(page)}&taille=${String(TAILLE_PAGE)}`));
  }

  async lireParametres(): Promise<ParametresPharmacie> {
    return versParametres(await this.http.lire<ParametresPharmacieDto>(PARAMETRES));
  }

  async designerParametres(designation: DesignationPharmacie, version: number): Promise<void> {
    await this.http.remplacer<unknown>(PARAMETRES, versDemandeDesignation(designation), version);
  }

  async designerCatalogueMedicaments(catalogueId: string | null): Promise<void> {
    await this.http.envoyer<unknown>(DESIGNATIONS, { role: ROLE_MEDICAMENT, ...(catalogueId === null ? {} : { catalogueId }) });
  }

  async listerAdministrations(patient: string, page: number): Promise<PageDe<AdministrationPatient>> {
    return versPageAdministrations(await this.http.lire<PageAdministrationsDto>(
      `/api/v1/patients/${encodeURIComponent(patient)}/administrations?page=${String(page)}&taille=${String(TAILLE_PAGE)}`));
  }
}
