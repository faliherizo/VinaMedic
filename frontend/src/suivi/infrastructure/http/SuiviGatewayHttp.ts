import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { SuiviGateway } from "../../application/port/SuiviGateway";
import type { Fenetre, LigneTemps } from "../../domaine/modele/LigneTemps";
import type { LigneTempsDto } from "../dto/LigneTempsDto";
import { versLigneTemps } from "../mappeur/mappeurSuivi";

export class SuiviGatewayHttp implements SuiviGateway {
  constructor(private readonly http: ClientHttp) {}

  async consulterLigneTemps(patient: string, fenetre: Fenetre | null): Promise<LigneTemps> {
    const bornes = fenetre === null ? "" : `?du=${encodeURIComponent(fenetre.du)}&au=${encodeURIComponent(fenetre.au)}`;
    return versLigneTemps(await this.http.lire<LigneTempsDto>(`/api/v1/patients/${encodeURIComponent(patient)}/ligne-temps${bornes}`));
  }
}
