import type { Antimicrobien, ChangementSurveillance } from "../modele/Antimicrobien";

/**
 * Changement proposé : retirer s'il existe une période en cours (même commencée dans le futur), sinon placer sous surveillance.
 * L'état du jour (`estSousSurveillance`) ne suffit pas : une période qui commence demain se retire déjà aujourd'hui.
 */
export function changementPropose(antimicrobien: Antimicrobien): ChangementSurveillance {
  return antimicrobien.surveillances.at(-1)?.fin === null ? "retrait" : "placement";
}
