import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { ConsommationGateway } from "../../application/port/ConsommationGateway";
import type { AntibiotiquesInfection, FenetreInfection } from "../../domaine/modele/AntibiotiquesInfection";
import type { Consommation, DimensionsConsommation, FiltresConsommation } from "../../domaine/modele/Consommation";
import { parametresDesFiltres } from "../../domaine/regle/filtres";
import type { AntibiotiquesInfectionDto, ConsommationDto, DimensionsConsommationDto } from "../dto/ConsommationDto";
import { versAntibiotiquesInfection, versConsommation, versDimensions } from "../mappeur/mappeurConsommation";

export class ConsommationGatewayHttp implements ConsommationGateway {
  constructor(private readonly http: ClientHttp) {}

  /** Paramètres répétés (`?unite=a&unite=b`), encodés ; taille de page commune à l'interface. */
  async calculer(filtres: FiltresConsommation): Promise<Consommation> {
    const requete = new URLSearchParams([...parametresDesFiltres(filtres), ["taille", String(TAILLE_PAGE)]]);
    return versConsommation(await this.http.lire<ConsommationDto>(`/api/v1/consommation/indicateurs?${requete.toString()}`));
  }

  async lireDimensions(): Promise<DimensionsConsommation> {
    return versDimensions(await this.http.lire<DimensionsConsommationDto>("/api/v1/consommation/dimensions"));
  }

  async lireAntibiotiquesInfection(patient: string, fenetre: FenetreInfection): Promise<AntibiotiquesInfection> {
    const requete = new URLSearchParams({ episodeLe: fenetre.episodeLe, joursAvant: String(fenetre.joursAvant),
      joursPendant: String(fenetre.joursPendant) });
    return versAntibiotiquesInfection(await this.http.lire<AntibiotiquesInfectionDto>(
      `/api/v1/patients/${encodeURIComponent(patient)}/antibiotiques-infection?${requete.toString()}`));
  }
}
