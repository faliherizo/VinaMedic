import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { JournalAccesGateway } from "../../application/port/JournalAccesGateway";
import { parametresDesCriteres } from "../../domaine/regle/criteresJournalAcces";
import type { CriteresJournalAcces, EntreeJournalAcces, PageJournalAcces, VerificationJournalAcces } from "../../domaine/modele/JournalAcces";
import type { EntreeJournalAccesDto, PageJournalAccesDto, VerificationJournalAccesDto } from "../dto/JournalAccesDto";

const RACINE = "/api/v1/acces/journal-acces";

function entree(dto: EntreeJournalAccesDto): EntreeJournalAcces {
  const chainage = dto.rang === undefined || dto.rang === null ? null
    : { rang: dto.rang, precedente: dto.precedente ?? "", empreinte: dto.empreinte ?? "" };
  return { horodatage: dto.horodatage, nature: dto.nature, sujet: dto.sujet, methode: dto.methode, origine: dto.origine, detail: dto.detail,
    chainage };
}

export class JournalAccesGatewayHttp implements JournalAccesGateway {
  constructor(private readonly http: ClientHttp) {}

  async lister(criteres: CriteresJournalAcces, page: number): Promise<PageJournalAcces> {
    const parametres = parametresDesCriteres(criteres);
    parametres.set("page", String(page));
    const dto = await this.http.lire<PageJournalAccesDto>(`${RACINE}?${parametres.toString()}`);
    return { ...dto, elements: dto.elements.map(entree) };
  }

  async verifier(): Promise<VerificationJournalAcces> {
    const dto = await this.http.lire<VerificationJournalAccesDto>(`${RACINE}/verification`);
    return { estIntegre: dto.estIntegre, maillons: dto.maillons, premierRangAltere: dto.premierRangAltere ?? null };
  }
}
