import { ErreurApi, type ConflitVersion } from "../commun/domaine/erreur/ErreursApi";
import type { FichierTelecharge } from "../commun/domaine/modele/FichierTelecharge";
import { TAILLE_PAGE } from "../commun/domaine/regle/pagination";
import type { MicrobiologieGateway } from "../microbiologie/application/port/MicrobiologieGateway";
import type { Antibiogramme, PageAntibiogrammes } from "../microbiologie/domaine/modele/Antibiogramme";
import type {
  AntibiogrammeCumule, DefinitionParametresCumul, FiltresCumul, FormatExportCumul, OptionsCumul, ParametresCumul,
} from "../microbiologie/domaine/modele/AntibiogrammeCumule";

const SEUIL_MAXIMAL = 1000;

/** Aucun isolat : le calcul servi par défaut. */
export const CUMUL_VIDE: AntibiogrammeCumule = { du: "", au: "", seuilMinimal: 30, versionParametres: 0, premiersIsolats: 0,
  organismes: [], antimicrobiens: [], cases: [] };

export const OPTIONS_VIDES: OptionsCumul = { installations: [], unites: [], typesSpecimen: [], organismes: [], antimicrobiens: [],
  classesAtc: [] };

/** Valeurs de l'API tant qu'aucune version n'est enregistrée : seuil 30, aucun spécimen de dépistage, version 0. */
export const PARAMETRES_INITIAUX: ParametresCumul = { seuilMinimal: 30, specimensDepistage: [], version: 0, specimens: [] };

function refus(champ: string, code: string): Promise<never> {
  return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ, code }]));
}

/** Mêmes refus que l'API sur la période (VM-14 §3) : bornes obligatoires, fin postérieure ou égale au début. */
function refusDePeriode(filtres: FiltresCumul): Promise<never> | null {
  if (filtres.du === "") return refus("du", "commun.validation.obligatoire");
  if (filtres.au === "") return refus("au", "commun.validation.obligatoire");
  if (filtres.au < filtres.du) return refus("au", "microbiologie.cumul.periode-invalide");
  return null;
}

/**
 * Doublure en mémoire : antibiogrammes par usager, déjà dans l'ordre de l'API (réceptions les plus récentes d'abord). Mêmes refus
 * que l'API : page hors bornes (400 nommant `page`), usager absent de `patientsInconnus` sinon servi (404 pour ceux qui y figurent).
 * L'antibiogramme cumulé servi est celui que le test fixe (le calcul CLSI M39 relève du serveur) ; la période et les paramètres
 * sont validés comme par l'API, et les paramètres s'écrivent sur la version lue (409 nommant `auteurCourant`).
 */
export class MicrobiologieMemoire implements MicrobiologieGateway {
  readonly demandes: { patient: string; page: number }[] = [];
  readonly patientsInconnus = new Set<string>();
  readonly calculs: FiltresCumul[] = [];
  readonly exports: { filtres: FiltresCumul; format: FormatExportCumul }[] = [];
  cumul: AntibiogrammeCumule = CUMUL_VIDE;
  options: OptionsCumul = OPTIONS_VIDES;
  parametres: ParametresCumul = PARAMETRES_INITIAUX;
  /** Refus imposé au prochain calcul et aux suivants (ex. 422 `microbiologie.cumul.perimetre-trop-large`). */
  refusDuCalcul: ErreurApi | null = null;
  private auteurCourant: ConflitVersion = { auteur: "Autre session", modifieLe: "2026-01-01T00:00:00Z" };

  constructor(private readonly antibiogrammes: Readonly<Record<string, readonly Antibiogramme[]>> = {}) {}

  listerAntibiogrammes(patient: string, page: number): Promise<PageAntibiogrammes> {
    this.demandes.push({ patient, page });
    if (page < 1) return refus("page", "commun.validation.invalide");
    if (this.patientsInconnus.has(patient)) return Promise.reject(new ErreurApi(404, "microbiologie.patient-introuvable"));
    const tous = this.antibiogrammes[patient] ?? [];
    return Promise.resolve({ elements: tous.slice((page - 1) * TAILLE_PAGE, page * TAILLE_PAGE), page,
      totalPages: Math.ceil(tous.length / TAILLE_PAGE), total: tous.length });
  }

  calculerAntibiogrammeCumule(filtres: FiltresCumul): Promise<AntibiogrammeCumule> {
    this.calculs.push(filtres);
    if (this.refusDuCalcul !== null) return Promise.reject(this.refusDuCalcul);
    return refusDePeriode(filtres) ?? Promise.resolve({ ...this.cumul, du: filtres.du, au: filtres.au });
  }

  exporterAntibiogrammeCumule(filtres: FiltresCumul, format: FormatExportCumul): Promise<FichierTelecharge> {
    this.exports.push({ filtres, format });
    return refusDePeriode(filtres) ?? Promise.resolve({ nom: `antibiogramme-cumule_${filtres.du}_${filtres.au}.${format}`,
      contenu: new Blob(["organisme;antimicrobien"]) });
  }

  lireOptionsCumul(): Promise<OptionsCumul> {
    return Promise.resolve(this.options);
  }

  lireParametresCumul(): Promise<ParametresCumul> {
    return Promise.resolve(this.parametres);
  }

  /** L'autre session enregistre une nouvelle version des paramètres (EF-03). */
  definirParAutrui(definition: DefinitionParametresCumul, auteur: ConflitVersion): void {
    this.auteurCourant = auteur;
    this.parametres = { ...this.parametres, ...definition, version: this.parametres.version + 1 };
  }

  definirParametresCumul(definition: DefinitionParametresCumul, version: number): Promise<void> {
    const { seuilMinimal } = definition;
    if (!Number.isInteger(seuilMinimal) || seuilMinimal < 1 || seuilMinimal > SEUIL_MAXIMAL) {
      return refus("seuilMinimal", "microbiologie.cumul.seuil-invalide");
    }
    if (version !== this.parametres.version) {
      return Promise.reject(new ErreurApi(409, "commun.conflit.modification-concurrente", [], this.auteurCourant));
    }
    this.parametres = { ...this.parametres, ...definition, version: version + 1 };
    return Promise.resolve();
  }
}
