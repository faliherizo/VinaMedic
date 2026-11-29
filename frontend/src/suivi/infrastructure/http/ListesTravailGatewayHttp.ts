import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";
import type { ListesTravailGateway, ModificationEntree } from "../../application/port/ListesTravailGateway";
import type {
  CriteresListe, Destinataire, EntreeListe, ListeTravail, NouvelleListe, OptionsListes, PageDe, SuiviUsager, UsagerListe,
} from "../../domaine/modele/ListesTravail";
import { requeteUsagers } from "../../domaine/regle/listesTravail";
import type {
  DestinataireSuiviDto, EntreeListeDto, ListeTravailDto, OptionsListesTravailDto, PageDto, SuiviUsagerDto, UsagerListeDto,
} from "../dto/ListesTravailDto";
import {
  annotationEnvoyee, versDemandeListe, versEntree, versListe, versOptions, versPage, versSuivi, versUsager,
} from "../mappeur/mappeurListesTravail";

const LISTES = "/api/v1/listes-travail";

function liste(id: string): string {
  return `${LISTES}/${encodeURIComponent(id)}`;
}

function suivi(patient: string): string {
  return `/api/v1/patients/${encodeURIComponent(patient)}/suivi`;
}

function page(numero: number): string {
  return `page=${String(numero)}&taille=${String(TAILLE_PAGE)}`;
}

export class ListesTravailGatewayHttp implements ListesTravailGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerListes(numero: number): Promise<PageDe<ListeTravail>> {
    return versPage(await this.http.lire<PageDto<ListeTravailDto>>(`${LISTES}?${page(numero)}`), versListe);
  }

  async lireListe(id: string): Promise<ListeTravail> {
    return versListe(await this.http.lire<ListeTravailDto>(liste(id)));
  }

  async lireOptions(): Promise<OptionsListes> {
    return versOptions(await this.http.lire<OptionsListesTravailDto>(`${LISTES}/options`));
  }

  async creerListe(nouvelle: NouvelleListe): Promise<ListeTravail> {
    return versListe(await this.http.envoyer<ListeTravailDto>(LISTES, versDemandeListe(nouvelle)));
  }

  async renommerListe(id: string, nom: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(liste(id), { nom: nom.trim() }, version);
  }

  async consulterUsagers(id: string, criteres: CriteresListe, numero: number): Promise<PageDe<UsagerListe>> {
    return versPage(await this.http.lire<PageDto<UsagerListeDto>>(`${liste(id)}/usagers?${requeteUsagers(criteres, numero,
      TAILLE_PAGE)}`), versUsager);
  }

  exporter(id: string, criteres: CriteresListe): Promise<FichierTelecharge> {
    const parametres = new URLSearchParams({ format: "xlsx", tri: criteres.tri, ordre: criteres.ordre });
    if (criteres.enAlerte) parametres.set("enAlerte", "true");
    return this.http.telecharger(`${liste(id)}/export?${parametres.toString()}`);
  }

  async inscrireUsager(id: string, patient: string, modification: ModificationEntree): Promise<EntreeListe> {
    return versEntree(await this.http.envoyer<EntreeListeDto>(`${liste(id)}/usagers`, { patientId: patient,
      annotation: annotationEnvoyee(modification.annotation), estRetire: modification.estRetire }));
  }

  async modifierUsager(id: string, patient: string, modification: ModificationEntree, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${liste(id)}/usagers/${encodeURIComponent(patient)}`, {
      annotation: annotationEnvoyee(modification.annotation), estRetire: modification.estRetire }, version);
  }

  async lireSuivi(patient: string): Promise<SuiviUsager> {
    return versSuivi(await this.http.lire<SuiviUsagerDto>(suivi(patient)));
  }

  async prendreEnCharge(patient: string, destinataire: string | null): Promise<void> {
    await this.http.envoyer<unknown>(suivi(patient), destinataire === null ? {} : { destinataireId: destinataire });
  }

  async transferer(patient: string, destinataire: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(suivi(patient), { destinataireId: destinataire }, version);
  }

  async listerDestinataires(numero: number): Promise<PageDe<Destinataire>> {
    return versPage(await this.http.lire<PageDto<DestinataireSuiviDto>>(`/api/v1/suivi/destinataires?${page(numero)}`),
      (dto) => ({ id: dto.id, nom: dto.nom }));
  }
}
