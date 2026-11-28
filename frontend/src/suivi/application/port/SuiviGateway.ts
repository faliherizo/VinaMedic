import type { Fenetre, LigneTemps } from "../../domaine/modele/LigneTemps";

/** Ligne du temps de l'usager (VM-08), lue avec la permission `suivi.ligne-temps.lire` ; chaque lecture est consignée. */
export interface SuiviGateway {
  /** Fenêtre demandée, ou les 14 derniers jours si elle est absente ; la réponse rend la fenêtre appliquée. */
  consulterLigneTemps(patient: string, fenetre: Fenetre | null): Promise<LigneTemps>;
}
