import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { ParcoursGateway } from "../../application/port/ParcoursGateway";
import type { CriteresReadmissions, CriteresSejours, InstallationParcours, PageSejours, Readmissions, Sejour } from "../../domaine/modele/Parcours";
import type { InstallationDto, PageSejoursDto, ReadmissionsDto, SejourDto, UniteDto } from "../dto/ParcoursDto";
import { versClinique, versReadmissions, versSejour } from "../mappeur/mappeurParcours";
import { TAILLE_PAGE } from "../../../commun/domaine/regle/pagination";

/** Séjours du patient, puis libellés des installations et des unités qu'ils mentionnent (référentiels bornés de MT-03). */
export class ParcoursGatewayHttp implements ParcoursGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerSejours(patient: string): Promise<readonly Sejour[]> {
    const sejours = await this.http.lire<readonly SejourDto[]>(`/api/v1/patients/${encodeURIComponent(patient)}/sejours`);
    if (sejours.length === 0) return [];
    const installations = await this.http.lire<readonly InstallationDto[]>("/api/v1/installations");
    const concernees = [...new Set(sejours.map((sejour) => sejour.installationId))];
    const unites = (await Promise.all(concernees.map((installation) => this.http.lire<readonly UniteDto[]>(
      `/api/v1/installations/${encodeURIComponent(installation)}/unites`)))).flat();
    const libelles = {
      installations: new Map(installations.map((installation) => [installation.id, `${installation.code} — ${installation.nom}`])),
      unites: new Map(unites.map((unite) => [unite.id, `${unite.code} — ${unite.nom}`])),
    };
    return sejours.map((sejour) => versSejour(sejour, libelles));
  }

  async calculerReadmissions(criteres: CriteresReadmissions): Promise<Readmissions> {
    const { page, ...filtres } = criteres;
    const parametres = new URLSearchParams(Object.entries(filtres).filter(([, valeur]) => valeur !== ""));
    parametres.set("page", String(page));
    parametres.set("taille", String(TAILLE_PAGE));
    return versReadmissions(await this.http.lire<ReadmissionsDto>(`/api/v1/parcours/readmissions?${parametres.toString()}`));
  }

  async listerSejoursInstallation(criteres: CriteresSejours): Promise<PageSejours> {
    const { page, ...filtres } = criteres;
    const parametres = new URLSearchParams(Object.entries(filtres).filter(([, valeur]) => valeur !== ""));
    parametres.set("page", String(page));
    parametres.set("taille", String(TAILLE_PAGE));
    const dto = await this.http.lire<PageSejoursDto>(`/api/v1/parcours/sejours?${parametres.toString()}`);
    return { page: dto.page, totalPages: dto.totalPages, total: dto.total, elements: dto.elements.map((sejour) => ({ id: sejour.id,
      patientId: sejour.patientId, numeroVisite: sejour.numeroVisite, admisLe: sejour.admisLe, sortiLe: sejour.sortiLe ?? null,
      dureeJours: sejour.dureeJours, clinique: versClinique(sejour.clinique),
      profil: { sexe: sejour.profil?.sexe ?? null, age: sejour.profil?.age ?? null } })) };
  }

  async listerInstallations(): Promise<readonly InstallationParcours[]> {
    const installations = await this.http.lire<readonly InstallationDto[]>("/api/v1/installations");
    return installations.filter((installation) => installation.estActive !== false)
      .map((installation) => ({ id: installation.id, code: installation.code, nom: installation.nom }));
  }
}
