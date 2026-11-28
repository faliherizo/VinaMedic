import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { Alerte, FiltresAlertes, Priorite } from "../modele/Decision";

export const AUCUN_FILTRE: FiltresAlertes = { etat: "", priorite: "", nouvellesDuJour: false };

/**
 * Priorité lisible sans la couleur (WCAG 1.4.1) : rang et libellé de l'échelle du tenant dans la langue demandée ; une priorité
 * retirée de l'échelle garde son code.
 */
export function libellePriorite(priorite: Alerte["priorite"], echelle: readonly Priorite[], langue: string): string {
  const echelon = echelle.find((candidat) => candidat.code === priorite.code);
  return echelon === undefined ? priorite.code : libelleTraduit(echelon.libelles, langue, echelon.code);
}

/** Nombre d'alertes de la page devenues nouvelles aujourd'hui (annoncé par une région `status`). */
export function nombreNouvellesDuJour(alertes: readonly Alerte[]): number {
  return alertes.filter((alerte) => alerte.estNouvelleDuJour).length;
}

/** Jour ISO (AAAA-MM-JJ) qui suit ce jour : un report vaut au plus tôt pour demain. */
export function lendemain(jour: string): string {
  const date = new Date(`${jour}T00:00:00Z`);
  date.setUTCDate(date.getUTCDate() + 1);
  return date.toISOString().slice(0, 10);
}

/** Aujourd'hui dans le fuseau du poste, au format ISO (AAAA-MM-JJ). */
export function aujourdhui(maintenant: Date): string {
  const decalage = maintenant.getTimezoneOffset() * 60_000;
  return new Date(maintenant.getTime() - decalage).toISOString().slice(0, 10);
}

/** Actions permises selon l'état : vue pour une nouvelle ; report et impertinence pour une alerte ouverte. */
export function actionsPermises(alerte: Alerte): { readonly vue: boolean; readonly report: boolean; readonly impertinence: boolean } {
  const ouverte = alerte.etat === "NOUVELLE" || alerte.etat === "VUE" || alerte.etat === "REPORTEE";
  return { vue: alerte.etat === "NOUVELLE", report: ouverte, impertinence: ouverte };
}
