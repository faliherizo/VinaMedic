import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { LaboratoireGateway } from "../../application/port/LaboratoireGateway";
import type { DesignationLaboratoire, ParametresLaboratoire } from "../../domaine/modele/Laboratoire";
import type { ParametresLaboratoireDto } from "../dto/LaboratoireDto";
import { versDemandeDesignation, versParametres } from "../mappeur/mappeurLaboratoire";

const PARAMETRES = "/api/v1/laboratoire/parametres";

export class LaboratoireGatewayHttp implements LaboratoireGateway {
  constructor(private readonly http: ClientHttp) {}

  async lireParametres(): Promise<ParametresLaboratoire> {
    return versParametres(await this.http.lire<ParametresLaboratoireDto>(PARAMETRES));
  }

  async designer(designation: DesignationLaboratoire): Promise<void> {
    await this.http.envoyer<unknown>(PARAMETRES, versDemandeDesignation(designation));
  }
}
