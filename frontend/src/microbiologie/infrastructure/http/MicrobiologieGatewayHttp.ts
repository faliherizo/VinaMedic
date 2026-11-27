import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { MicrobiologieGateway } from "../../application/port/MicrobiologieGateway";
import type { PageAntibiogrammes } from "../../domaine/modele/Antibiogramme";
import type { PageAntibiogrammesDto } from "../dto/AntibiogrammeDto";
import { versPageAntibiogrammes } from "../mappeur/mappeurMicrobiologie";

export class MicrobiologieGatewayHttp implements MicrobiologieGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerAntibiogrammes(patient: string, page: number): Promise<PageAntibiogrammes> {
    return versPageAntibiogrammes(await this.http.lire<PageAntibiogrammesDto>(
      `/api/v1/patients/${encodeURIComponent(patient)}/antibiogrammes?page=${String(page)}&taille=${String(TAILLE_PAGE)}`));
  }
}
