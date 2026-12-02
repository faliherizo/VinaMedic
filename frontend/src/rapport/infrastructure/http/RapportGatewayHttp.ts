import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { RapportGateway } from "../../application/port/RapportGateway";
import type { CriteresRapport, FormatExport, ModeleRapport, SaisieModeleRapport, TableauRapport, TypeRapport } from "../../domaine/modele/Rapport";
import type { ModeleRapportDto, TableauRapportDto, TypeRapportDto } from "../dto/RapportDto";
import { depuisCriteres, depuisSaisie, versModele, versTableau, versType } from "../mappeur/mappeurRapport";

const RAPPORT = "/api/v1/rapport";
const MODELES = `${RAPPORT}/modeles`;

export class RapportGatewayHttp implements RapportGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerTypes(): Promise<readonly TypeRapport[]> {
    return (await this.http.lire<readonly TypeRapportDto[]>(`${RAPPORT}/types`)).map(versType);
  }

  async executer(criteres: CriteresRapport): Promise<TableauRapport> {
    return versTableau(await this.http.envoyer<TableauRapportDto>(`${RAPPORT}/executions`, depuisCriteres(criteres)));
  }

  exporter(criteres: CriteresRapport, format: FormatExport): Promise<FichierTelecharge> {
    return this.http.telecharger(`${RAPPORT}/exports?format=${encodeURIComponent(format)}`, depuisCriteres(criteres));
  }

  async listerModeles(): Promise<readonly ModeleRapport[]> {
    return (await this.http.lire<readonly ModeleRapportDto[]>(MODELES)).map(versModele);
  }

  async creerModele(saisie: SaisieModeleRapport): Promise<void> {
    await this.http.envoyer<unknown>(MODELES, depuisSaisie(saisie));
  }

  async modifierModele(id: string, saisie: SaisieModeleRapport, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${MODELES}/${encodeURIComponent(id)}`, depuisSaisie(saisie), version);
  }

  async executerModele(id: string): Promise<TableauRapport> {
    return versTableau(await this.http.lire<TableauRapportDto>(`${MODELES}/${encodeURIComponent(id)}/execution`));
  }
}
