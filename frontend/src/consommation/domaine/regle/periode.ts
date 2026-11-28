import type { Periode } from "../modele/ErreurSaisie";

const MS_PAR_JOUR = 86_400_000;
const DATE_ISO = /^(\d{4})-(\d{2})-(\d{2})$/;

function deuxChiffres(valeur: number): string {
  return String(valeur).padStart(2, "0");
}

/** Date locale au format ISO `AAAA-MM-JJ`. */
export function dateIso(date: Date): string {
  return `${String(date.getFullYear())}-${deuxChiffres(date.getMonth() + 1)}-${deuxChiffres(date.getDate())}`;
}

/**
 * Période proposée quand l'URL n'en porte pas : le mois civil complet qui précède la date donnée (horloge fournie par l'appelant),
 * un mois écoulé étant le cas d'usage des indicateurs de consommation.
 */
export function moisPrecedentComplet(aujourdhui: Date): Periode {
  const premier = new Date(aujourdhui.getFullYear(), aujourdhui.getMonth() - 1, 1);
  const dernier = new Date(aujourdhui.getFullYear(), aujourdhui.getMonth(), 0);
  return { du: dateIso(premier), au: dateIso(dernier) };
}

/** Jour (minuit UTC, en millisecondes) d'une date ISO valide, sinon nul (« 2026-02-30 » n'existe pas). */
export function jourDe(texte: string): number | null {
  const parties = DATE_ISO.exec(texte);
  if (parties === null) return null;
  const [annee, mois, jour] = [Number(parties[1]), Number(parties[2]), Number(parties[3])];
  const instant = Date.UTC(annee, mois - 1, jour);
  const relu = new Date(instant);
  return relu.getUTCMonth() === mois - 1 && relu.getUTCDate() === jour ? instant : null;
}

/** Nombre de jours de la période, bornes incluses (dates supposées valides). */
export function joursDeLaPeriode(du: number, au: number): number {
  return Math.round((au - du) / MS_PAR_JOUR) + 1;
}
