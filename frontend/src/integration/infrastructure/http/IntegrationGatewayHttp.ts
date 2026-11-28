import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { IntegrationGateway } from "../../application/port/IntegrationGateway";
import type {
  Connecteur, Ecouteur, InstallationEmettrice, LotMigration, NouveauConnecteur, PageExceptions, PageLots, ResultatRejeu,
} from "../../domaine/modele/Integration";
import type {
  ConnecteurDto, EcouteurDto, IdentifiantCreeDto, PageMessagesDto, ReceptionDto, TypeIdentifiantDto,
} from "../dto/IntegrationDto";
import { versConnecteur, versDemandeConnecteur, versEcouteur, versMessage, versResultatRejeu } from "../mappeur/mappeurIntegration";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";

const INTEGRATION = "/api/v1/integration";

export class IntegrationGatewayHttp implements IntegrationGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerConnecteurs(): Promise<readonly Connecteur[]> {
    return (await this.http.lire<readonly ConnecteurDto[]>(`${INTEGRATION}/connecteurs`)).map(versConnecteur);
  }

  async creerConnecteur(nouveau: NouveauConnecteur): Promise<string> {
    return (await this.http.envoyer<IdentifiantCreeDto>(`${INTEGRATION}/connecteurs`, versDemandeConnecteur(nouveau))).id;
  }

  async changerEtat(connecteur: string, actif: boolean): Promise<void> {
    await this.http.envoyer<unknown>(`${INTEGRATION}/connecteurs/${encodeURIComponent(connecteur)}/${actif ? "reactivation" : "desactivation"}`, {});
  }

  async listerExceptions(page: number): Promise<PageExceptions> {
    const dto = await this.http.lire<PageMessagesDto>(`${INTEGRATION}/exceptions?page=${String(page)}&taille=${String(TAILLE_PAGE)}`);
    return { elements: dto.elements.map(versMessage), page: dto.page, totalPages: dto.totalPages, total: dto.total };
  }

  async rejouer(message: string): Promise<ResultatRejeu> {
    return versResultatRejeu(await this.http.envoyer<ReceptionDto>(`${INTEGRATION}/exceptions/${encodeURIComponent(message)}/rejeu`));
  }

  listerInstallations(): Promise<readonly InstallationEmettrice[]> {
    return this.http.lire<readonly InstallationEmettrice[]>("/api/v1/installations");
  }

  async listerTypesIdentifiant(): Promise<readonly string[]> {
    const types = await this.http.lire<readonly TypeIdentifiantDto[]>("/api/v1/referentiels/types-identifiant");
    return types.filter((type) => type.estActif).map((type) => type.code);
  }

  chargerLot(connecteur: string, contenu: string): Promise<LotMigration> {
    return this.http.envoyer<LotMigration>(`${INTEGRATION}/connecteurs/${encodeURIComponent(connecteur)}/lots`, { contenu });
  }

  listerLots(page: number): Promise<PageLots> {
    return this.http.lire<PageLots>(`${INTEGRATION}/lots?page=${String(page)}&taille=${String(TAILLE_PAGE)}`);
  }

  async listerEcouteurs(): Promise<readonly Ecouteur[]> {
    return (await this.http.lire<readonly EcouteurDto[]>(`${INTEGRATION}/ecouteurs`)).map(versEcouteur);
  }
}
