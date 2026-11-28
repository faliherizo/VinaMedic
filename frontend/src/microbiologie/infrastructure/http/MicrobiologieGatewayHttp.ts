import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { MicrobiologieGateway } from "../../application/port/MicrobiologieGateway";
import type { PageAntibiogrammes } from "../../domaine/modele/Antibiogramme";
import type {
  AntibiogrammeCumule, DefinitionParametresCumul, FiltresCumul, FormatExportCumul, OptionsCumul, ParametresCumul,
} from "../../domaine/modele/AntibiogrammeCumule";
import { requeteDesFiltres as requete } from "../../domaine/regle/filtresCumul";
import type { AntibiogrammeCumuleDto, OptionsCumulDto, ParametresCumulDto } from "../dto/AntibiogrammeCumuleDto";
import type { PageAntibiogrammesDto } from "../dto/AntibiogrammeDto";
import {
  versAntibiogrammeCumule, versDemandeParametresCumul, versOptionsCumul, versParametresCumul,
} from "../mappeur/mappeurAntibiogrammeCumule";
import { versPageAntibiogrammes } from "../mappeur/mappeurMicrobiologie";

const CUMULS = "/api/v1/microbiologie/antibiogrammes-cumules";
const PARAMETRES_CUMUL = "/api/v1/microbiologie/parametres-cumul";

export class MicrobiologieGatewayHttp implements MicrobiologieGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerAntibiogrammes(patient: string, page: number): Promise<PageAntibiogrammes> {
    return versPageAntibiogrammes(await this.http.lire<PageAntibiogrammesDto>(
      `/api/v1/patients/${encodeURIComponent(patient)}/antibiogrammes?page=${String(page)}&taille=${String(TAILLE_PAGE)}`));
  }

  async calculerAntibiogrammeCumule(filtres: FiltresCumul): Promise<AntibiogrammeCumule> {
    return versAntibiogrammeCumule(await this.http.lire<AntibiogrammeCumuleDto>(`${CUMULS}?${requete(filtres)}`));
  }

  exporterAntibiogrammeCumule(filtres: FiltresCumul, format: FormatExportCumul): Promise<FichierTelecharge> {
    return this.http.telecharger(`${CUMULS}/export?${requete(filtres, ["format", format])}`);
  }

  async lireOptionsCumul(): Promise<OptionsCumul> {
    return versOptionsCumul(await this.http.lire<OptionsCumulDto>(`${CUMULS}/options`));
  }

  async lireParametresCumul(): Promise<ParametresCumul> {
    return versParametresCumul(await this.http.lire<ParametresCumulDto>(PARAMETRES_CUMUL));
  }

  async definirParametresCumul(definition: DefinitionParametresCumul, version: number): Promise<void> {
    await this.http.remplacer<unknown>(PARAMETRES_CUMUL, versDemandeParametresCumul(definition), version);
  }
}
