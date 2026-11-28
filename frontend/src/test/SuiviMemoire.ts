import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { SuiviGateway } from "../suivi/application/port/SuiviGateway";
import { fenetreVoisine } from "../suivi/domaine/regle/axe";
import type { Fenetre, LigneTemps } from "../suivi/domaine/modele/LigneTemps";

/** Fenêtre que le serveur applique sans borne demandée dans les essais : les 14 jours finissant le 14 novembre 2026. */
export const FENETRE_PAR_DEFAUT: Fenetre = { du: "2026-11-01", au: "2026-11-14" };

/**
 * Doublure en mémoire : une ligne du temps par usager, rendue sur la fenêtre demandée (celle par défaut sinon). Mêmes refus que
 * l'API : usager de `patientsInconnus` → 404, fenêtre inversée → 400 nommant `au`.
 */
export class SuiviMemoire implements SuiviGateway {
  readonly demandes: { patient: string; fenetre: Fenetre | null }[] = [];
  readonly patientsInconnus = new Set<string>();

  constructor(private readonly lignes: Readonly<Record<string, Omit<LigneTemps, "du" | "au" | "patientId">>> = {}) {}

  consulterLigneTemps(patient: string, fenetre: Fenetre | null): Promise<LigneTemps> {
    this.demandes.push({ patient, fenetre });
    if (this.patientsInconnus.has(patient)) return Promise.reject(new ErreurApi(404, "suivi.patient-introuvable"));
    const appliquee = fenetre ?? FENETRE_PAR_DEFAUT;
    if (appliquee.au < appliquee.du) {
      return Promise.reject(new ErreurApi(400, "commun.validation.invalide", [{ champ: "au", code: "suivi.ligne-temps.periode-invalide" }]));
    }
    const contenu = this.lignes[patient] ?? { sejours: [], antibiotiques: [], cultures: [], analyses: [] };
    const estParDefaut = appliquee.du === FENETRE_PAR_DEFAUT.du;
    const vide = { sejours: [], antibiotiques: [], cultures: [], analyses: [] };
    return Promise.resolve({ patientId: patient, ...appliquee, ...(estParDefaut ? contenu : vide) });
  }
}

/** Fenêtre précédant celle par défaut (navigation des essais). */
export const FENETRE_PRECEDENTE: Fenetre = fenetreVoisine(FENETRE_PAR_DEFAUT, -1);
