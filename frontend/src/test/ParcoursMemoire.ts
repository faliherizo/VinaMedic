import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { ParcoursGateway } from "../parcours/application/port/ParcoursGateway";
import type { CriteresReadmissions, CriteresSejours, InstallationParcours, PageSejours, Readmissions, Sejour, SejourListe } from "../parcours/domaine/modele/Parcours";

/** Doublure en mémoire : séjours déjà libellés, par patient. */
export class ParcoursMemoire implements ParcoursGateway {
  liste: SejourListe[] = [];
  installations: InstallationParcours[] = [];
  readonly demandes: CriteresSejours[] = [];

  constructor(private readonly sejours: Readonly<Record<string, readonly Sejour[]>> = {}) {}

  listerSejoursInstallation(criteres: CriteresSejours): Promise<PageSejours> {
    this.demandes.push(criteres);
    if (criteres.dureeMin !== "" && criteres.dureeMax !== "" && Number(criteres.dureeMin) > Number(criteres.dureeMax)) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "duree", code: "parcours.sejours.duree-invalide" }]));
    }
    const retenus = this.liste.filter((sejour) => criteres.dureeMin === "" || sejour.dureeJours >= Number(criteres.dureeMin));
    return Promise.resolve({ elements: retenus.slice((criteres.page - 1) * 10, criteres.page * 10), page: criteres.page,
      totalPages: Math.max(1, Math.ceil(retenus.length / 10)), total: retenus.length });
  }

  /** ST-18 : résultat fixé par le test ; même refus que l'API pour un délai hors bornes. */
  readmissions: Readmissions = { sejoursIndex: 0, readmissions: 0, taux: null, delaiJours: 30, elements: [], page: 1, totalPages: 0, total: 0 };
  readonly demandesReadmissions: CriteresReadmissions[] = [];

  calculerReadmissions(criteres: CriteresReadmissions): Promise<Readmissions> {
    this.demandesReadmissions.push(criteres);
    if (criteres.delaiJours !== "" && (Number(criteres.delaiJours) < 1 || Number(criteres.delaiJours) > 365)) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "delaiJours", code: "parcours.readmissions.delai-invalide" }]));
    }
    return Promise.resolve(this.readmissions);
  }

  listerInstallations(): Promise<readonly InstallationParcours[]> {
    return Promise.resolve(this.installations);
  }

  listerSejours(patient: string): Promise<readonly Sejour[]> {
    return Promise.resolve(this.sejours[patient] ?? []);
  }
}
