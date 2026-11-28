import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import { TAILLE_PAGE } from "../commun/domaine/regle/pagination";
import type { MicrobiologieGateway } from "../microbiologie/application/port/MicrobiologieGateway";
import type { Antibiogramme, PageAntibiogrammes } from "../microbiologie/domaine/modele/Antibiogramme";

/**
 * Doublure en mémoire : antibiogrammes par usager, déjà dans l'ordre de l'API (réceptions les plus récentes d'abord). Mêmes refus
 * que l'API : page hors bornes (400 nommant `page`), usager absent de `patientsInconnus` sinon servi (404 pour ceux qui y figurent).
 */
export class MicrobiologieMemoire implements MicrobiologieGateway {
  readonly demandes: { patient: string; page: number }[] = [];
  readonly patientsInconnus = new Set<string>();

  constructor(private readonly antibiogrammes: Readonly<Record<string, readonly Antibiogramme[]>> = {}) {}

  listerAntibiogrammes(patient: string, page: number): Promise<PageAntibiogrammes> {
    this.demandes.push({ patient, page });
    if (page < 1) return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "page", code: "commun.validation.invalide" }]));
    if (this.patientsInconnus.has(patient)) return Promise.reject(new ErreurApi(404, "microbiologie.patient-introuvable"));
    const tous = this.antibiogrammes[patient] ?? [];
    return Promise.resolve({ elements: tous.slice((page - 1) * TAILLE_PAGE, page * TAILLE_PAGE), page,
      totalPages: Math.ceil(tous.length / TAILLE_PAGE), total: tous.length });
  }
}
